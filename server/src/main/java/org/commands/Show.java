package org.commands;

import org.managers.CollectionManager;
import org.managers.CommandManager;
import org.unrealfff.commands.Command;
import org.unrealfff.managers.Handler;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;
import org.unrealfff.utility.Response;
/**
 * Класс команды для вывода
 */
public class Show extends Command{
    private final Console console;
    private final CollectionManager collectionManager;
    /**
     * Стандартный конструктор команды clear
     * @param console консоль для ввода/вывода
     * @param collectionManager менеджер коллекции для взаимодействия
     */
    public Show(Console console, CollectionManager collectionManager) {
        super("show", "show - shows collection");
        this.console = console;
        this.collectionManager = collectionManager;
    }

    /**
     * Выполняет команду Show.
     * @return ResultResponse - результат выполнения команды.
     */
    @Override
    public Response execute(String[] arguments) {
        if (!arguments[1].isEmpty()) return new Response(0, "wrong usage of the command '" + getName() + "'");

        return new Response(collectionManager.toString());
    }
}