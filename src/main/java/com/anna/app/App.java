package com.anna.app;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import com.anna.core.Device;
import com.anna.factory.DeviceRegistry;
import com.anna.home.AnnaFacade;
import com.anna.home.Room;
import com.anna.core.decorators.AutoOffScheduler;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class App extends Application {

    private final Map<Room, VBox> roomCards = new HashMap<>();

    // Per-device countdown managers (so we can show live "N s" and cancel)
    private final Map<Device, Countdown> countdowns = new ConcurrentHashMap<>();

    // UI countdown ticks
    private static final ScheduledExecutorService TICK_EXEC =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "UI-Countdown-Ticks");
                t.setDaemon(true);
                return t;
            });

    @Override
    public void start(Stage stage) {
        //Load built-in device types into the registry once
        DeviceRegistry.bootstrapDefaults();

        //create rooms (you can start empty)
        Room living  = new Room("Living Room");
        Room kitchen = new Room("Kitchen");
        Room office  = new Room("Office");

        // Optional starters
        living.addDevice(DeviceRegistry.create("Light"));
        living.addDevice(DeviceRegistry.create("TV"));
        living.addDevice(DeviceRegistry.create("Door"));

        kitchen.addDevice(DeviceRegistry.create("Fridge"));
        kitchen.addDevice(DeviceRegistry.create("Microwave"));

        office.addDevice(DeviceRegistry.create("PC"));
        office.addDevice(DeviceRegistry.create("Thermostat"));

        List<Room> rooms = List.of(living, kitchen, office);
        AnnaFacade anna = new AnnaFacade(rooms);

        // Main grid of room cards
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(12));

        int row = 0;
        for (Room r : rooms) {
            VBox card = buildRoomCard(r);
            roomCards.put(r, card);
            grid.add(card, 0, row++);
        }

        // Facade scene buttons
        Button morning = new Button("Morning Mode");
        Button night   = new Button("Night Mode");
        Button away    = new Button("Leave Home");

        morning.setOnAction(e -> { anna.morningRoutine(); refreshAll(); });
        night.setOnAction(e -> { anna.nightMode();      refreshAll(); });
        away.setOnAction(e -> { anna.leaveHome();       refreshAll(); });

        HBox controls = new HBox(10, morning, night, away);
        controls.setPadding(new Insets(0, 12, 12, 12));

        BorderPane root = new BorderPane();
        root.setCenter(grid);
        root.setBottom(controls);

        Scene scene = new Scene(root, 560, 700);
        stage.setScene(scene);
        stage.setTitle("Anna Smart Home");
        stage.show();
    }

    /** Build a visual card for a room, with device rows and an "Add Device" button. */
    private VBox buildRoomCard(Room room) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(10));
        card.setStyle("-fx-border-color:#333;-fx-border-radius:12;-fx-background-radius:12;-fx-background-color:#ececec;");

        Label title = new Label(room.getName());
        title.setStyle("-fx-font-size:16px;-fx-font-weight:bold;");
        card.getChildren().add(title);

        // device rows
        for (Device d : room.getDevices()) {
            card.getChildren().add(makeDeviceRow(room, d));
        }

        // add-device button
        Button add = new Button("➕ Add Device");
        add.setMaxWidth(Double.MAX_VALUE);
        add.setOnAction(e -> showAddDeviceDialog(room));
        card.getChildren().add(new Separator());
        card.getChildren().add(add);

        return card;
    }

    /** Create one row for a device with:
     *  [ ON/OFF ] and [ Turn off after N s ] visible only if device is ON.
     *  If a countdown is running, show [Auto-off in X s] and [Cancel].
     */
    private HBox makeDeviceRow(Room room, Device d) {
        Button toggle = new Button(label(d));
        toggle.setMaxWidth(Double.MAX_VALUE);
        toggle.setOnAction(e -> {
            // manual toggle cancels countdowns
            cancelCountdownIfAny(d);
            d.toggle();
            toggle.setText(label(d));
            refreshCard(room); // re-render the row (button visibility changes)
        });

        // second area (right side of the row)
        HBox rightBox = new HBox(6);
        rightBox.setFillHeight(true);

        // if device has active countdown
        if (countdowns.containsKey(d)) {
            rightBox.getChildren().add(makeActiveCountdownUI(room, d));
        }
        else if (d.isOn()) {
            Button autoOffBtn = new Button("Turn off after N s");
            autoOffBtn.setOnAction(e -> {
                // ask for N seconds
                TextInputDialog dlg = new TextInputDialog("5");
                dlg.setTitle("Auto-Off");
                dlg.setHeaderText("Turn off " + d.getName() + " after N seconds");
                dlg.setContentText("N (seconds):");
                Optional<String> res = dlg.showAndWait();
                if (res.isEmpty()) return;

                int n;
                try { n = Math.max(1, Integer.parseInt(res.get())); }
                catch (NumberFormatException ex) {
                    new Alert(Alert.AlertType.ERROR, "Please enter a valid integer (>=1).").showAndWait();
                    return;
                }

                startCountdown(room, d, n);
            });
            rightBox.getChildren().add(autoOffBtn);
        }

        return new HBox(10, toggle, rightBox);
    }

    /** Start a countdown for device d for n seconds: swap UI to counter+cancel and schedule actual auto-off. */
    private void startCountdown(Room room, Device d, int n) {
        cancelCountdownIfAny(d);

        //Create countdown model
        Countdown c = new Countdown(n);
        countdowns.put(d, c);

        AutoOffScheduler.schedule(d, n, () -> {
            // auto-off finished; remove countdown and refresh UI
            countdowns.remove(d);
            refreshCard(room);
        });

        // to start UI ticker to update the label
        c.ticker = TICK_EXEC.scheduleAtFixedRate(() -> {
            int left = c.remaining.decrementAndGet();
            if (left <= 0) {
                ScheduledFuture<?> t = c.ticker;
                if (t != null) t.cancel(false);
            } else {
                Platform.runLater(() -> refreshCard(room));
            }
        }, 1, 1, TimeUnit.SECONDS);

        // Refresh this room to swap the button → countdown UI
        refreshCard(room);
    }

    /** Build the active countdown UI ( "Auto-off in X s" + Cancel ). */
    private HBox makeActiveCountdownUI(Room room, Device d) {
        Countdown c = countdowns.get(d);
        int left = (c != null) ? Math.max(0, c.remaining.get()) : 0;

        Label countdownLabel = new Label("Auto-off in " + left + " s");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(e -> {
            cancelCountdownIfAny(d);
            refreshCard(room);
        });

        HBox box = new HBox(6, countdownLabel, cancelBtn);
        return box;
    }

    /** Cancel countdown (UI + scheduled jobs) if present. */
    private void cancelCountdownIfAny(Device d) {
        Countdown c = countdowns.remove(d);
        if (c != null) {
            if (c.ticker != null) c.ticker.cancel(false);
            AutoOffScheduler.cancel(d);
        }
    }

    /** Open a ChoiceDialog listing registry devices, then add and re-render the card. */
    private void showAddDeviceDialog(Room room) {
        var choices = DeviceRegistry.availableDevices();
        if (choices.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "No registered devices.").showAndWait();
            return;
        }

        ChoiceDialog<String> dlg = new ChoiceDialog<>(choices.get(0), choices);
        dlg.setTitle("Add Device");
        dlg.setHeaderText("Choose a device to add to " + room.getName());
        dlg.setContentText("Device type:");
        dlg.showAndWait().ifPresent(name -> {
            try {
                Device d = DeviceRegistry.create(name);
                room.addDevice(d);
                refreshCard(room);
            } catch (IllegalArgumentException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            }
        });
    }

    /** Rebuild a single room card after devices change or timer ticks. */
    private void refreshCard(Room room) {
        VBox card = roomCards.get(room);
        if (card == null) return;

        card.getChildren().clear();

        Label title = new Label(room.getName());
        title.setStyle("-fx-font-size:16px;-fx-font-weight:bold;");
        card.getChildren().add(title);

        for (Device d : room.getDevices()) {
            card.getChildren().add(makeDeviceRow(room, d));
        }

        Button add = new Button("➕ Add Device");
        add.setMaxWidth(Double.MAX_VALUE);
        add.setOnAction(e -> showAddDeviceDialog(room));
        card.getChildren().add(new Separator());
        card.getChildren().add(add);
    }

    /** Update labels/rows of all device cards (after scenes). */
    private void refreshAll() {
        roomCards.keySet().forEach(this::refreshCard);
    }

    private static String label(Device d) {
        return d.getName() + (d.isOn() ? " (on)" : " (off)");
    }

    /** Small holder for an active countdown. */
    private static class Countdown {
        final AtomicInteger remaining;
        volatile ScheduledFuture<?> ticker;
        Countdown(int seconds) {
            this.remaining = new AtomicInteger(seconds);
        }
    }

    public static void main(String[] args) { launch(); }
}