package org.commands;

import org.managers.CollectionManager;
import org.unrealfff.commands.Command;
import org.unrealfff.managers.Handler;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;
import org.unrealfff.utility.Response;

import java.time.LocalDate;
/**
 * Класс команды для добавления минимального элемента в коллекцию
 */
public class AddIfMin extends Command{
    private final Console console;
    private final CollectionManager collectionManager;
    /**
     * Стандартный конструктор команды add
     * @param console
     * @param cm
     */
    public AddIfMin(Console console, CollectionManager cm){
        super("add_if_min", "add_if_min {element} - adds 1 element to collection if it is the lowest one");
        this.console = console;
        this.collectionManager = cm;
    }

    @Override
    public Response execute(String[] arguments) {
        try {
            if(arguments.length < 2 || arguments[1].isEmpty()) {
                System.out.println("Error: Empty arguments provided");
                return new Response(0, "wrong usage of the command '" + getName() + "'");
            }

            System.out.println("Processing new element addition...");

            // Split input data
            String[] routeData = arguments[1].split(",");
            if (routeData.length < 7) {
                System.out.println("Error: Insufficient data fields received: " + routeData.length + " (required: 7)");
                return new Response(0, "could not create object - data is missing");
            }

            // Временно установим ID в 1, он будет заменен в методе add коллекции
            routeData[0] = "1";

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
            if(route.getDistance() == null) {
                System.out.println("Error: distance is null");
                return new Response(0, "given route has null distance");
            }
            System.out.println("Attempting to add Route to collection...");
            boolean flag = true;
            // Добавляем дракона в коллекцию (ID будет установлен автоматически)
            for (var i : collectionManager.getCollection()) {
                if(i.getDistance() != null && i.compareTo(route) <= 0) {
                    flag = false;
                    break;
                }
            }
            if(flag) {
                if (collectionManager.add(route)) {
                    return new Response("route added to the collection");
                } else {
                    return new Response("this route already exists");
                }
            }
            else{
                return new Response("given route is not minimal");
            }
        } catch (Exception e) {
            System.out.println("Error occurred while adding element: " + e.getMessage());
            return new Response(0, "could not add object to the collection: " + e.getMessage());
        }
    }
}