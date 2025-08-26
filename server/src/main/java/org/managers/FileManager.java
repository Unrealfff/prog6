package org.managers;



import com.opencsv.*;
import org.unrealfff.models.Route;
import org.unrealfff.utility.Console;

import java.io.*;
import java.util.LinkedHashSet;

public class FileManager {
    private final String fileName;
    private final Console console;
    /**
     * Класс для чтения и записи в файл
     */
    public FileManager(String fileName, Console console) {
        this.fileName = fileName;
        this.console = console;
    }

    /**
     * Преобразует коллекцию в CSV-строку.
     * @param collection
     * @return CSV-строка
     */
    private String collection2CSV (LinkedHashSet<Route> collection) {
        try {
            StringWriter stringWriter = new StringWriter();
            CSVWriter csvWriter = new CSVWriter(stringWriter);
            for (var e : collection) {
                csvWriter.writeNext(Route.toArray(e));
            }
            String csv = stringWriter.toString();
            return csv;
        }
        catch (Exception e) {
            console.printError("Serialization error");
            return null;
        }
    }

    /**
     * Записывает коллекцию в файл.
     * @param collection
     */
    public void writeCollection(LinkedHashSet<Route> collection) {
        FileWriter writer = null;
        try {
            var csv = collection2CSV(collection);
            if (csv == null) return;
            writer = new FileWriter(new File(fileName));
            try {
                writer.write(csv);
                writer.close();
            }
            catch (IOException e) {
                console.printError("could not save collection");
            }

        }
        catch (NullPointerException | IOException e) {
            console.printError("file not found");
        }
        finally {
            try {
                writer.close();
            }
            catch(IOException e) {
                console.printError("could not close the file");
            }
            catch (NullPointerException e) {
                //console.printError("no file");
            }
        }
    }

    /**
     * Преобразует CSV-строку в коллекцию.
     * @param s-строка
     * @return коллекция
     */
    private LinkedHashSet<Route> CSV2collection(String s) {
        try {
            StringReader sr = new StringReader(s);
            CSVReader csvReader = new CSVReader(sr);
            LinkedHashSet<Route> ds = new LinkedHashSet<>();
            String[] record;
            while ((record = csvReader.readNext()) != null) {
                Route d = Route.fromArray(record);
                if (d != null && d.validate())
                    ds.add(d);
                else
                    console.printError("file contains corrupted data");
            }
            csvReader.close();
            return ds;
        } catch (Exception e) {
            console.printError("deserialization error");
            return null;
        }
    }

    /**
     * Считывает коллекцию из файл.
     */
    public void readCollection(LinkedHashSet<Route> collection) {
        if (fileName != null && !fileName.isEmpty()) {
            try (var fileReader = new BufferedInputStream(new FileInputStream(fileName))) {
                var s = new StringBuilder("");
                int data;
                while ((data = fileReader.read()) != -1) {
                    s.append((char) data);
                    //s.append("\n");
                }
                collection.clear();
                collection.addAll(CSV2collection(s.toString()));
                if (collection != null) {
                    console.println("collection loaded");
                    return;
                } else
                    console.printError("no collection in file");
            } catch (IOException exception) {
                console.printError("file not found");
            } catch (IllegalStateException exception) {
                console.printError("strange");
                System.exit(0);
            }
        }
        else {
            console.printError("no file provided");
            System.exit(1);
        }
        collection = new LinkedHashSet<>();
    }
}
