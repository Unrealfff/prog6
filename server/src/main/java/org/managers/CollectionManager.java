package org.managers;

import org.unrealfff.models.Route;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.stream.Collectors;
import java.util.stream.Stream;
/**
 * Класс для управления коллекцией
 */
public class CollectionManager {
    private Integer currentId = 1;
    private LinkedHashSet<Route> collection = new LinkedHashSet<>();
    private LocalDateTime lastInitTime;
    private LocalDateTime lastSaveTime;
    private final FileManager fileManager;

    public CollectionManager(FileManager fileManager) {
        this.lastInitTime = null;
        this.lastSaveTime = null;
        this.fileManager = fileManager;
    }

    public boolean update(Route route) {
        if (!isContain(route)) return false;
        this.collection.remove(getById(route.getId()));
        this.collection.add(route);
        return true;
    }

    /**
     * @return Последнее время инициализации.
     */
    public LocalDateTime getLastInitTime() {
        return lastInitTime;
    }

    /**
     * @return Последнее время сохранения.
     */
    public LocalDateTime getLastSaveTime() {
        return lastSaveTime;
    }

    /**
     * @return коллекция.
     */
    public LinkedHashSet<Route> getCollection() {
        return collection;
    }

    /**
     * Получить route по id
     */
    public Route getById(Integer id) {
        var iter = collection.iterator();
        while (iter.hasNext()) {
            Route route = iter.next();
            if(route.getId() == id) return route;
        }
        return  null;
    }

    /**
     * Содержит ли колекции route
     */
    public boolean isContain(Route e) { return e == null || getById(e.getId()) != null; }

    /**
     * Получить свободный id
     */
    public int getFreeId() {
        currentId = getNextId();
        return currentId;
    }

    /**
     * Добавляет route
     */
    public boolean add(Route a) {
        if(a == null) return false;
        //System.out.println(a);
        Integer id = getFreeId();
        Route route = new Route(id, a.getName(), a.getCoordinates(), a.getCreationDate(), a.getFrom(),
                a.getTo(), a.getDistance());
        if (isContain(route) || !route.validate()) return false;
        collection.add(route);
        currentId = id + 1;
        return true;
    }

    /**
     * Удаляет route по id
     */
    public boolean remove(Integer id) {
        /*var a = getById(id);
        if (a == null) return false;
        collection.remove(a);
        return true;*/
        var a = getById(id);
        if (a == null) return false;

        collection = collection.stream()
                .filter(route -> !route.getId().equals(id))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (collection.isEmpty()) {
            resetIdCounter();
        }
        return true;
    }

    private void resetIdCounter() {
        this.currentId = 1;
    }

    public void clear() {
        this.collection.clear();
        currentId = 0;
    }

    public boolean init() {
        collection.clear();
        fileManager.readCollection(collection);
        lastInitTime = LocalDateTime.now();
        boolean hasConflict = collection.stream()
                .anyMatch(e -> getById(e.getId()) == null);
        if(hasConflict) {
            collection.clear();
            return false;
        }
        //collection.forEach(r -> System.out.println(r.toFormatString()));
        //System.out.println("\n\n\n");
        this.currentId = getNextId();
        sort();
        //collection.forEach(r -> System.out.println(r.toFormatString()));
        return true;
    }
    private Integer getNextId() {
        return collection.stream()
                .mapToInt(Route::getId).max()
                .orElse(0) + 1;
    }

    public LinkedHashSet<Route> sortedByName() {
        return collection.stream().sorted(Comparator.comparingInt(r -> r.getName().length()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }


    /**
     * Сохраняет коллекцию в файл
     */
    public void save() {
        fileManager.writeCollection(collection);
        lastSaveTime = LocalDateTime.now();
    }

    @Override
    public String toString() {
        if (collection.isEmpty()) return "collection is empty";
        return sortedByName().stream()
                .map(Route::toFormatString)
                .collect(Collectors.joining("\n\n"))
                .trim();
    }

        public void sort() {
            LinkedHashSet<Route> nulls = collection.stream()
                    .filter(r -> r.getDistance() == null)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            LinkedHashSet<Route> notNulls = collection.stream().filter(route -> route.getDistance() != null)
                    .sorted((r1, r2) -> Float.compare(r1.getDistance(), r2.getDistance()))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            collection = Stream.concat(notNulls.stream(), nulls.stream()).collect(Collectors.toCollection(LinkedHashSet::new));
            /*LinkedList<Route> routeList = new LinkedList<>(this.collection);
            routeList.sort((obj1, obj2) -> {
                    Route a = (Route) obj1;
                    Route b = (Route) obj2;
                        if (a.getDistance() != null && b.getDistance() != null) {
                            return Float.compare(b.getDistance(), a.getDistance());
                        }
                        else if(a.getDistance() != null) {
                            return 1;
                        }
                        else if(b.getDistance() != null) {
                            return -1;
                        }
                        else{
                            return 0;
                        }
            }
            );
            this.collection = new LinkedHashSet<>(routeList);*/
    }
}