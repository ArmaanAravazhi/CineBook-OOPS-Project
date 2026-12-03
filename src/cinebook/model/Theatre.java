package cinebook.model;

import java.util.ArrayList;

public class Theatre {
    private String name;
    private ArrayList<Show> shows;

    public Theatre(String name) {
        this.name = name;
        this.shows = new ArrayList<Show>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ArrayList<Show> getShows() {
        return shows;
    }

    public void addShow(Show show) {
        shows.add(show);
    }

    public boolean removeShow(Show show) {
        return shows.remove(show);
    }

    @Override
    public String toString() {
        return name + " (" + shows.size() + " shows)";
    }
}
