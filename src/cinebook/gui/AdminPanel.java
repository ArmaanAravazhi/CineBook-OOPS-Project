package cinebook.gui;

import cinebook.exception.ShowNotFoundException;
import cinebook.model.Movie;
import cinebook.model.Show;
import cinebook.service.BookingManager;
import cinebook.service.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Iterator;

public class AdminPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final BookingManager manager;
    private final JTabbedPane tabs;
    private final JLabel statusLabel;

    private DefaultListModel<Movie> movieListModel;
    private JList<Movie> movieList;
    private JTextField movieIdField;
    private JTextField movieTitleField;
    private JTextField movieGenreField;
    private JTextField movieDurationField;

    private DefaultListModel<Show> showListModel;
    private JList<Show> showList;
    private JTextField showIdField;
    private JComboBox<Movie> showMovieCombo;
    private JTextField showTimeField;
    private JTextField showRowsField;
    private JTextField showColsField;
    private JTextField showPriceField;

    public AdminPanel() {
        super(new BorderLayout(8, 8));
        this.manager = BookingManager.getInstance();
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tabs = new JTabbedPane();
        tabs.addTab("Manage Movies", buildMoviesTab());
        tabs.addTab("Manage Shows", buildShowsTab());

        statusLabel = new JLabel(" ");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        add(tabs, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        refreshLists();
        suggestIds();
    }

    // ------------------------------------------------------------ Movies tab

    private JPanel buildMoviesTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        movieListModel = new DefaultListModel<Movie>();
        movieList = new JList<Movie>(movieListModel);
        movieList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        movieList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                Object display = value;
                if (value instanceof Movie) {
                    Movie m = (Movie) value;
                    display = m.getMovieId() + "  |  " + m.getTitle() + "  (" + m.getGenre()
                            + ", " + m.getDurationMins() + " min)";
                }
                return super.getListCellRendererComponent(list, display, index,
                        isSelected, cellHasFocus);
            }
        });
        JScrollPane scroll = new JScrollPane(movieList);
        scroll.setBorder(BorderFactory.createTitledBorder("Movies"));
        panel.add(scroll, BorderLayout.CENTER);

        movieIdField = new JTextField();
        movieTitleField = new JTextField();
        movieGenreField = new JTextField();
        movieDurationField = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 8));
        form.add(new JLabel("Movie ID:"));
        form.add(movieIdField);
        form.add(new JLabel("Title:"));
        form.add(movieTitleField);
        form.add(new JLabel("Genre:"));
        form.add(movieGenreField);
        form.add(new JLabel("Duration (mins):"));
        form.add(movieDurationField);

        JButton addButton = new JButton("Add Movie");
        JButton removeButton = new JButton("Remove Selected");
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addMovie();
            }
        });
        removeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeMovie();
            }
        });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 6));
        buttons.add(addButton);
        buttons.add(removeButton);

        JPanel east = new JPanel(new BorderLayout(8, 8));
        east.setBorder(BorderFactory.createTitledBorder("Movie Details"));
        east.setPreferredSize(new Dimension(340, 200));
        east.add(form, BorderLayout.NORTH);
        east.add(buttons, BorderLayout.SOUTH);
        panel.add(east, BorderLayout.EAST);
        return panel;
    }

    private void addMovie() {
        String id = movieIdField.getText().trim();
        String title = movieTitleField.getText().trim();
        String genre = movieGenreField.getText().trim();
        String durationText = movieDurationField.getText().trim();

        if (id.length() == 0 || title.length() == 0 || genre.length() == 0
                || durationText.length() == 0) {
            showError("All movie fields are required.");
            return;
        }
        if (containsPipe(id) || containsPipe(title) || containsPipe(genre)) {
            showError("The '|' character is not allowed in movie fields.");
            return;
        }
        int duration;
        try {
            duration = Integer.parseInt(durationText);
        } catch (NumberFormatException ex) {
            showError("Duration must be a whole number of minutes.");
            return;
        }
        if (duration <= 0) {
            showError("Duration must be greater than zero.");
            return;
        }
        if (manager.findMovie(id) != null) {
            showError("A movie with ID '" + id + "' already exists.");
            return;
        }

        manager.addMovie(new Movie(id, title, genre, duration));
        FileHandler.saveMovies(manager.getMovies());

        movieTitleField.setText("");
        movieGenreField.setText("");
        movieDurationField.setText("");
        refreshLists();
        suggestIds();
        setStatus("Movie '" + title + "' added.");
    }

    private void removeMovie() {
        Movie m = movieList.getSelectedValue();
        if (m == null) {
            showError("Select a movie to remove.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove '" + m.getTitle() + "'?\nAll its shows will be removed and "
                        + "their confirmed bookings cancelled.",
                "Confirm Removal", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        boolean removed = manager.removeMovie(m.getMovieId());
        persist();
        refreshLists();
        suggestIds();
        if (removed) {
            setStatus("Movie '" + m.getTitle() + "' removed.");
        } else {
            showError("Movie could not be found.");
        }
    }

    // ------------------------------------------------------------- Shows tab

    private JPanel buildShowsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        showListModel = new DefaultListModel<Show>();
        showList = new JList<Show>(showListModel);
        showList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        showList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                Object display = value;
                if (value instanceof Show) {
                    Show s = (Show) value;
                    display = s.getShowId() + "  |  " + s.getMovie().getTitle() + "  |  "
                            + s.getShowTime() + "  |  " + s.getRows() + "x" + s.getCols()
                            + " seats  |  base " + String.format("%.2f", s.getBasePrice());
                }
                return super.getListCellRendererComponent(list, display, index,
                        isSelected, cellHasFocus);
            }
        });
        JScrollPane scroll = new JScrollPane(showList);
        scroll.setBorder(BorderFactory.createTitledBorder("Shows"));
        panel.add(scroll, BorderLayout.CENTER);

        showIdField = new JTextField();
        showMovieCombo = new JComboBox<Movie>();
        showTimeField = new JTextField("2026-12-01 18:00");
        showRowsField = new JTextField("6");
        showColsField = new JTextField("8");
        showPriceField = new JTextField("200.0");

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 8));
        form.add(new JLabel("Show ID:"));
        form.add(showIdField);
        form.add(new JLabel("Movie:"));
        form.add(showMovieCombo);
        form.add(new JLabel("Show time:"));
        form.add(showTimeField);
        form.add(new JLabel("Rows (1-26):"));
        form.add(showRowsField);
        form.add(new JLabel("Columns (1-20):"));
        form.add(showColsField);
        form.add(new JLabel("Base price:"));
        form.add(showPriceField);

        JButton addButton = new JButton("Add Show");
        JButton removeButton = new JButton("Remove Selected");
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addShow();
            }
        });
        removeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeShow();
            }
        });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 6));
        buttons.add(addButton);
        buttons.add(removeButton);

        JPanel east = new JPanel(new BorderLayout(8, 8));
        east.setBorder(BorderFactory.createTitledBorder("Show Details"));
        east.setPreferredSize(new Dimension(360, 300));
        east.add(form, BorderLayout.NORTH);
        east.add(buttons, BorderLayout.SOUTH);
        panel.add(east, BorderLayout.EAST);
        return panel;
    }

    private void addShow() {
        String id = showIdField.getText().trim();
        Movie movie = (Movie) showMovieCombo.getSelectedItem();
        String time = showTimeField.getText().trim();

        if (id.length() == 0 || time.length() == 0) {
            showError("Show ID and show time are required.");
            return;
        }
        if (movie == null) {
            showError("Add a movie first, then select it for the show.");
            return;
        }
        if (containsPipe(id) || containsPipe(time)) {
            showError("The '|' character is not allowed in show fields.");
            return;
        }

        int rows;
        int cols;
        double price;
        try {
            rows = Integer.parseInt(showRowsField.getText().trim());
            cols = Integer.parseInt(showColsField.getText().trim());
            price = Double.parseDouble(showPriceField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Rows, columns and price must be valid numbers.");
            return;
        }
        if (rows < 1 || rows > 26 || cols < 1 || cols > 20) {
            showError("Rows must be 1-26 and columns must be 1-20.");
            return;
        }
        if (price <= 0) {
            showError("Base price must be greater than zero.");
            return;
        }
        if (showIdExists(id)) {
            showError("A show with ID '" + id + "' already exists.");
            return;
        }

        manager.addShow(new Show(id, movie, time, rows, cols, price));
        FileHandler.saveShows(manager.getShows());

        refreshLists();
        suggestIds();
        setStatus("Show " + id + " added for '" + movie.getTitle() + "'.");
    }

    private void removeShow() {
        Show s = showList.getSelectedValue();
        if (s == null) {
            showError("Select a show to remove.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove show " + s.getShowId() + "?\nConfirmed bookings for it will be cancelled.",
                "Confirm Removal", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            manager.removeShow(s.getShowId());
            persist();
            refreshLists();
            suggestIds();
            setStatus("Show " + s.getShowId() + " removed.");
        } catch (ShowNotFoundException ex) {
            showError(ex.getMessage());
        }
    }

    // --------------------------------------------------------------- Helpers

    private void refreshLists() {
        movieListModel.clear();
        showMovieCombo.removeAllItems();
        ArrayList<Movie> movies = manager.getMoviesSorted();
        Iterator<Movie> mit = movies.iterator();
        while (mit.hasNext()) {
            Movie m = mit.next();
            movieListModel.addElement(m);
            showMovieCombo.addItem(m);
        }

        showListModel.clear();
        Iterator<Show> sit = manager.getShows().iterator();
        while (sit.hasNext()) {
            showListModel.addElement(sit.next());
        }
    }

    private void suggestIds() {
        movieIdField.setText(nextMovieId());
        showIdField.setText(nextShowId());
    }

    private String nextMovieId() {
        int n = manager.getMovies().size() + 1;
        String id;
        do {
            id = "M" + String.format("%03d", n);
            n++;
        } while (manager.findMovie(id) != null);
        return id;
    }

    private String nextShowId() {
        int n = manager.getShows().size() + 1;
        String id;
        do {
            id = "S" + String.format("%03d", n);
            n++;
        } while (showIdExists(id));
        return id;
    }

    private boolean showIdExists(String id) {
        try {
            manager.findShow(id);
            return true;
        } catch (ShowNotFoundException e) {
            return false;
        }
    }

    private void persist() {
        FileHandler.saveMovies(manager.getMovies());
        FileHandler.saveShows(manager.getShows());
        FileHandler.saveBookings(manager.getBookings());
    }

    private boolean containsPipe(String s) {
        return s.indexOf('|') >= 0;
    }

    private void setStatus(String message) {
        statusLabel.setForeground(new Color(0, 110, 0));
        statusLabel.setText(message);
    }

    private void showError(String message) {
        statusLabel.setForeground(Color.RED);
        statusLabel.setText(message);
        JOptionPane.showMessageDialog(this, message, "Admin Error", JOptionPane.ERROR_MESSAGE);
    }
}
