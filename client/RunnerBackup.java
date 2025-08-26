package org.utility;

import org.commands.ExecuteScript;
import org.commands.Exit;
import org.managers.NetworkManager;
import org.unrealfff.commands.Commands;
import org.unrealfff.commands.Container;
import org.unrealfff.managers.Handler;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;
import org.unrealfff.utility.Response;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;

public class Runner {
    private Console console;
    private Map<Commands,String[]> commands;
    private final List<String> scriptStack = new ArrayList<>();
    private int lengthRecursion = -1;
    private NetworkManager networkManager;


    public Runner(NetworkManager networkManager, Console console, Map<Commands,String[]> commands) {
        this.console = console;
        this.networkManager = networkManager;
        this.commands=commands;
    }

    /**
     * Интерактивный режим
     */
    public void interactiveMode() {
        try {
            Response commandStatus;
            String[] userCommand = {"", ""};

            while (true) {
                try {
                    console.prompt();
                    userCommand = (console.readln().trim() + " ").split(" ", 2);
                    userCommand[1] = userCommand[1].trim();
                    console.println(userCommand[0]);
                    commandStatus = launchCommand(userCommand);
                    if (commandStatus.getMessage().equals("exit")) break;
                    console.println(commandStatus.getMessage());
                } catch (NoSuchElementException e) {
                    console.printError("Ошибка при чтении команды. Попробуйте снова.");
                    console.selectConsole();
                } catch (IllegalStateException e) {
                    console.printError("Непредвиденная ошибка при выполнении команды. Попробуйте снова.");
                    console.selectConsole();
                }
            }
        } catch (Exception e) {
            console.printError("Критическая ошибка. Завершение работы.");
            System.exit(1);
        }
    }

    /**
     * Функция проверки скрипта на наличие рекурсии
     *
     * @param argument      название запускаемого скрипта
     * @param scriptScanner сканер скрипта
     * @return true, если скрипт можно запускать
     */
    private boolean checkRecursion(String argument, Scanner scriptScanner) {
        var recStart = -1;
        var i = 0;
        for (String script : scriptStack) {
            i++;
            if (argument.equals(script)) {
                if (recStart < 0) recStart = i;
                if (lengthRecursion < 0) {
                    console.selectConsole();
                    console.println("Была замечена рекурсия.\nВведите максимальную глубину рекурсии (0..500)");
                    while (lengthRecursion < 0 || lengthRecursion > 500) {
                        try {
                            console.prompt();
                            lengthRecursion = Integer.parseInt(console.readln().trim());
                            if (lengthRecursion < 0 || lengthRecursion > 500) {
                                console.println("Длина не распознана");
                            }
                        } catch (NumberFormatException e) {
                            console.println("Длина не распознана");
                        }
                    }
                    console.selectFile(scriptScanner);
                }
                if (i > recStart + lengthRecursion || i > 500)
                    return false;
            }
        }
        return true;
    }

    /**
     * Режим работы скрипта
     * @param argument название файла со скриптом
     * @return возвращает ответ о выполнении скрипта
     */
    private Response scriptMode(String argument) {
        String[] userCommand = {"", ""};
        StringBuilder executionOutput = new StringBuilder();

        if (!new File(argument).exists()) return new Response(0, "Файл не существет!");
        if (!Files.isReadable(Paths.get(argument))) return new Response(0, "Прав для чтения нет!");

        scriptStack.add(argument);
        try (Scanner scriptScanner = new Scanner(new File(argument))) {

            Response commandStatus;

            if (!scriptScanner.hasNext()) throw new NoSuchElementException();
            console.selectFile(scriptScanner);
            do {
                userCommand = (console.readln().trim() + " ").split(" ", 2);
                userCommand[1] = userCommand[1].trim();
                while (console.canReadln() && userCommand[0].isEmpty()) {
                    userCommand = (console.readln().trim() + " ").split(" ", 2);
                    userCommand[1] = userCommand[1].trim();
                }
                executionOutput.append(console.getPrompt() + String.join(" ", userCommand) + "\n");
                var needLaunch = true;
                if (userCommand[0].equals("execute_script")) {
                    needLaunch = checkRecursion(userCommand[1], scriptScanner);
                }
                commandStatus = needLaunch ? launchCommand(userCommand) : new Response("Превышена максимальная глубина рекурсии");
                if (userCommand[0].equals("execute_script")) console.selectFile(scriptScanner);
                executionOutput.append(commandStatus.getMessage() + "\n");
            } while (commandStatus.getExitCode() == 1 && !commandStatus.getMessage().equals("exit") && console.canReadln());

            console.selectConsole();
            if (commandStatus.getExitCode() == 0 && !(userCommand[0].equals("execute_script") && !userCommand[1].isEmpty())) {
                executionOutput.append("Проверьте скрипт на корректность введенных данных\n");
            }

            return new Response(commandStatus.getExitCode(), executionOutput.toString());
        } catch (FileNotFoundException exception) {
            return new Response(0, "Файл со скриптом не найден");
        } catch (NoSuchElementException exception) {
            return new Response(0, "Файл со скриптом пуст");
        } catch (IllegalStateException exception) {
            console.printError("Непредвиденная ошибка");
            System.exit(0);
        } finally {
            scriptStack.remove(scriptStack.size() - 1);
        }
        return new Response("");
    }

    /**
     * Функиция загрузки команды
     * @param userCommand загружаемая команда
     * @return возвращает ответ о выполнении программы
     */
    private Response launchCommand(String[] userCommand) {
        if (userCommand[0].equals("")) return new Response("");
        var command = Commands.get(userCommand[0]);
        if(!commands.containsKey(command)) {
            command=null;
        }

        if (command == null)
            return new Response(0, "Команда '" + userCommand[0] + "' не найдена. Наберите 'help' для справки");

        try {
            switch (userCommand[0]) {
                case "execute_script" -> {
                    Response tmp = new ExecuteScript(console).execute(userCommand);
                    if (tmp.getExitCode() != 1) return tmp;
                    Response tmp2 = scriptMode(userCommand[1]);
                    return new Response(tmp2.getExitCode(), tmp.getMessage() + "\n" + tmp2.getMessage().trim());
                }
                default -> {
                    byte[] bytes;
                    /*if (command == Commands.Add) {
                        try {
                            Route route = Handler.getRoute(console, 0, LocalDate.now());
                            if (route == null) {
                                return new Response(0, "Ошибка при создании объекта. Проверьте введенные данные.");
                            }
                            bytes = NetworkManager.serializeData(new Container(command, route.toString()));
                        } 
                        catch (NoSuchElementException e) {
                            console.selectConsole();
                            return new Response(0, "Ошибка при чтении данных. Попробуйте снова.");
                        } catch (IllegalStateException e) {
                            console.selectConsole();
                            return new Response(0, "Непредвиденная ошибка при вводе данных. Попробуйте снова.");
                        }
                    } else if (command == Commands.Update) {
                        try {
                            Route route = Handler.getRoute(console, Integer.parseInt(userCommand[1]), LocalDate.now());
                            if (route == null) {
                                return new Response(0, "Ошибка при создании объекта. Проверьте введенные данные.");
                            }
                            bytes = NetworkManager.serializeData(new Container(command, route.toString()));
                        } catch (NoSuchElementException e) {
                            console.selectConsole();
                            return new Response(0, "Ошибка при чтении данных. Попробуйте снова.");
                        } catch (IllegalStateException e) {
                            console.selectConsole();
                            return new Response(0, "Непредвиденная ошибка при вводе данных. Попробуйте снова.");
                        } catch (NumberFormatException e) {
                            return new Response(0, "Неверный формат ID");
                        }
                    } /*else if (command == Commands.Help) {
                        console.println(new Help(console,commands).apply(userCommand).getMessage());
                        return new Response(0,"");
                    }*/
                    if(command.needsRoute()) {
                        try {
                            Route route = null;
                            try {
                                route = Handler.getRoute(console, Integer.parseInt(userCommand[1]), LocalDate.now());
                            }
                            catch (NumberFormatException e) {
                                route = Handler.getRoute(console, -1, LocalDate.now());
                            }
                            if (route == null) {
                                return new Response(0, "Ошибка при создании объекта. Проверьте введенные данные.");
                            }
                            bytes = NetworkManager.serializeData(new Container(command, route.toString()));
                        } catch (NoSuchElementException e) {
                            console.selectConsole();
                            return new Response(0, "Ошибка при чтении данных. Попробуйте снова.");
                        } catch (IllegalStateException e) {
                            console.selectConsole();
                            return new Response(0, "Непредвиденная ошибка при вводе данных. Попробуйте снова.");
                        }
                    }
                    else if (command == Commands.Exit) {
                        bytes = NetworkManager.serializeData(new Container(Commands.Save, ""));
                        networkManager.sendData(bytes);
                        return new Exit(console).execute(userCommand);
                    } else {
                        bytes = NetworkManager.serializeData(new Container(command, userCommand[1]));
                    }

                    networkManager.sendData(bytes);
                    var data = networkManager.receiveData(5069);
                    return NetworkManager.deserializeData(data);
                }
            }
        } catch (Exception e) {
            console.printError("Произошла ошибка при выполнении команды: " + e.getMessage());
            return new Response(0, "Ошибка выполнения команды. Попробуйте снова.");
        }
    }
}
