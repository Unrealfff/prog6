package org.commands;

import org.managers.CollectionManager;
import org.unrealfff.commands.Command;
import org.unrealfff.managers.Handler;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;
import org.unrealfff.utility.Response;

/**
 * Команда clear очищает колллекцию
 */
public class Clear extends Command{
    final private Console console;
    final private CollectionManager collectionManager;
    /**
     * Стандартный конструктор команды clear
     * @param c консоль для ввода/вывода
     * @param cm менеджер коллекции для взаимодействия
     */
    public Clear(Console c,CollectionManager cm){
        super("clear", "clear - clears collection");
        console = c;
        this.collectionManager = cm;
    }
    /**
     * Выполняет команду clear
     * @return ResultResponse - результат выполнения команды.
     */
    @Override
    public Response execute(String[] arguments) {
        if (!arguments[1].isEmpty()) return new Response(0, "wrong usage of the command '" + getName() + "'");
        collectionManager.clear();
        return new Response("collection has been cleared");
    }
}
