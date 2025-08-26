package org.commands;

import org.managers.CollectionManager;
import org.managers.CommandManager;
import org.unrealfff.commands.Command;
import org.unrealfff.managers.Handler;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;
import org.unrealfff.utility.Response;

import java.time.LocalDate;
/**
 * Класс команды для обновления элемента
 */
public class Update extends Command{
    private final Console console;
    private final CollectionManager collectionManager;
    /**
     * Стандартный конструктор команды add
     * @param console console
     * @param cm commandmanager
     */
    public Update(Console console, CollectionManager cm){
        super("update", "update id {element} - updates every field of route with given id in the collection");
        this.console = console;
        this.collectionManager = cm;
    }

    /**
     * Применение команды Add.
     * @param arguments Аргумент для выполнения (проверяем, что их не передали).
     * @return ResultResponse - результат выполнения команды.
     */
    @Override
    public Response execute(String[] arguments) {
        if (arguments[1].isEmpty()) return new Response(0, "wrong usage of the command '"+ getName()+"'");
        Integer id;
        System.out.println("Processing new element addition...");

        // Split input data
        String[] routeData = arguments[1].split(",");
        if (routeData.length < 7) {
            System.out.println("Error: Insufficient data fields received: " + routeData.length + " (required: 7)");
            return new Response(0, "could not create object - data is missing");
        }

        // Временно установим ID в 1, он будет заменен в методе add коллекции
        //routeData[0] = "1";

        System.out.println("Creating Route object from provided data...");

        // Create Route with temporary ID
        Route route = Route.fromArray(routeData);
        if (route == null) {
            System.out.println("Error: Failed to create Route object. Invalid data format");
            return new Response(0, "could not create object - data is incorrect");
        }

        if (!route.validate()) {
            System.out.println("Error: Route object validation failed");
            return new Response(0, "could not create object - data is incorrect");
        }

        if (collectionManager.update(route)) {
                return new Response("router updated");
            }
        else {
                return new Response("this route does not exist");
        }
    }
}
