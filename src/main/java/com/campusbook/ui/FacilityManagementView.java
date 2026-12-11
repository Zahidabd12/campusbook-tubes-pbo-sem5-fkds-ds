
package com.campusbook.ui;

import com.campusbook.model.Facility;
import com.campusbook.service.FacilityService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Tampilan pengelolaan fasilitas kampus untuk Admin.
 * Modul Facility Management — Gama.
 */
public class FacilityManagementView extends VBox {

    private final FacilityService facilityService;
    private final Runnable onBack;

    private final TableView<Facility> facilityTable = new TableView<>();

    private final ObservableList<Facility> facilityData =
            FXCollections.observableArrayList();

    private final TextField searchField = new TextField();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final Label feedbackLabel = new Label();

    public FacilityManagementView(
            FacilityService facilityService,
            Runnable onBack) {

        if (facilityService == null) {
            throw new IllegalArgumentException(
                    "FacilityService tidak boleh null."
            );
        }

        this.facilityService = facilityService;
        this.onBack = onBack != null ? onBack : () -> {
        };

        setSpacing(14);
        setPadding(new Insets(20));
        setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(
                createHeader(),
                createFilterSection(),
                createFacilityTable(),
                feedbackLabel
        );

        loadFacilities();
    }

    // HEADER

    private HBox createHeader() {
        Label title = new Label("Manajemen Fasilitas Kampus");

        title.setStyle(
                "-fx-font-size: 20px;" +
                "-fx-font-weight: bold;"
        );

        Button backButton = new Button("Kembali");
        backButton.setOnAction(e -> onBack.run());

        HBox header = new HBox(12, title, backButton);
        header.setAlignment(Pos.CENTER_LEFT);

        return header;
    }

    // FILTER DAN PENCARIAN

    private HBox createFilterSection() {
        searchField.setPromptText("Cari nama fasilitas...");
        searchField.setPrefWidth(200);

        searchField.focusedProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue) {
                        searchField.selectAll();
                    }
                }
        );

        typeFilter.getItems().setAll(
                "Semua Jenis",
                "Aula",
                "Laboratorium",
                "Olahraga",
                "Ruangan"
        );

        typeFilter.setEditable(true);
        typeFilter.setValue("Semua Jenis");
        typeFilter.setPrefWidth(150);

        statusFilter.getItems().setAll(
                "Semua Status",
                "Aktif",
                "Nonaktif"
        );

        statusFilter.setValue("Semua Status");
        statusFilter.setPrefWidth(130);

        Button searchButton = new Button("Cari");
        Button refreshButton = new Button("Refresh");
        Button addButton = new Button("+ Tambah Fasilitas");

        searchButton.setOnAction(e -> searchFacilities());
        searchField.setOnAction(e -> searchFacilities());
        typeFilter.setOnAction(e -> searchFacilities());
        statusFilter.setOnAction(e -> searchFacilities());

        refreshButton.setOnAction(e -> loadFacilities());
        addButton.setOnAction(e -> showAddFacilityDialog());

        HBox filterSection = new HBox(
                10,
                searchField,
                typeFilter,
                statusFilter,
                searchButton,
                refreshButton,
                addButton
        );

        filterSection.setAlignment(Pos.CENTER_LEFT);

        return filterSection;
    }

    // TABEL FASILITAS

    private TableView<Facility> createFacilityTable() {

        TableColumn<Facility, Integer> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleIntegerProperty(
                        data.getValue().getId()
                ).asObject()
        );

        TableColumn<Facility, String> nameColumn =
                new TableColumn<>("Nama Fasilitas");

        nameColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getName()
                )
        );

        TableColumn<Facility, String> typeColumn =
                new TableColumn<>("Jenis");

        typeColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getType()
                )
        );

        TableColumn<Facility, Integer> capacityColumn =
                new TableColumn<>("Kapasitas");

        capacityColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleIntegerProperty(
                        data.getValue().getCapacity()
                ).asObject()
        );

        TableColumn<Facility, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().isActive()
                                ? "Aktif"
                                : "Nonaktif"
                )
        );

        // Pengaturan lebar dan perataan kolom.
        idColumn.setStyle("-fx-alignment: CENTER;");
        nameColumn.setStyle("-fx-alignment: CENTER-LEFT;");
        typeColumn.setStyle("-fx-alignment: CENTER;");
        capacityColumn.setStyle("-fx-alignment: CENTER;");
        statusColumn.setStyle("-fx-alignment: CENTER;");

        idColumn.setPrefWidth(55);
        nameColumn.setPrefWidth(220);
        typeColumn.setPrefWidth(120);
        capacityColumn.setPrefWidth(90);
        statusColumn.setPrefWidth(100);

        // KOLOM AKSI

        TableColumn<Facility, Void> actionColumn =
                new TableColumn<>("Aksi");

        actionColumn.setMinWidth(215);
        actionColumn.setPrefWidth(215);
        actionColumn.setMaxWidth(220);

        actionColumn.setCellFactory(column -> new TableCell<>() {

            private final Button detailButton = new Button("Detail");
            private final Button editButton = new Button("Edit");
            private final Button deactivateButton =
                    new Button("Nonaktifkan");
            private final Button activateButton =
                    new Button("Aktifkan");

            private final HBox firstRow =
                    new HBox(6, detailButton, editButton);

            private final HBox secondRow =
                    new HBox(6, deactivateButton, activateButton);

            private final VBox buttons =
                    new VBox(6, firstRow, secondRow);

            {
                detailButton.setPrefWidth(65);
                editButton.setPrefWidth(55);
                deactivateButton.setPrefWidth(100);
                activateButton.setPrefWidth(80);

                firstRow.setAlignment(Pos.CENTER_LEFT);
                secondRow.setAlignment(Pos.CENTER_LEFT);
                buttons.setAlignment(Pos.CENTER_LEFT);

                detailButton.setOnAction(event -> {
                    Facility selected = getCurrentFacility();

                    if (selected != null) {
                        showFacilityDetail(selected);
                    }
                });

                editButton.setOnAction(event -> {
                    Facility selected = getCurrentFacility();

                    if (selected != null) {
                        showEditFacilityDialog(selected);
                    }
                });

                deactivateButton.setOnAction(event -> {
                    Facility selected = getCurrentFacility();

                    if (selected != null) {
                        showDeactivateConfirmation(selected);
                    }
                });

                activateButton.setOnAction(event -> {
                    Facility selected = getCurrentFacility();

                    if (selected != null) {
                        showActivateConfirmation(selected);
                    }
                });
            }

            private Facility getCurrentFacility() {
                int index = getIndex();

                if (getTableView() == null
                        || index < 0
                        || index >= getTableView().getItems().size()) {
                    return null;
                }

                return getTableView().getItems().get(index);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                Facility facility = empty
                        ? null
                        : getCurrentFacility();

                if (facility == null) {
                    setGraphic(null);
                    return;
                }

                deactivateButton.setDisable(!facility.isActive());
                activateButton.setDisable(facility.isActive());

                setGraphic(buttons);
            }
        });

        facilityTable.getColumns().setAll(
                List.of(
                        idColumn,
                        nameColumn,
                        typeColumn,
                        capacityColumn,
                        statusColumn,
                        actionColumn
                )
        );

        facilityTable.setItems(facilityData);

        facilityTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        VBox.setVgrow(facilityTable, Priority.ALWAYS);

        return facilityTable;
    }

    // TAMBAH FASILITAS

    private void showAddFacilityDialog() {
        Dialog<Facility> dialog = new Dialog<>();

        dialog.setTitle("Tambah Fasilitas");
        dialog.setHeaderText(
                "Masukkan informasi fasilitas baru"
        );

        ButtonType saveButtonType = new ButtonType(
                "Simpan",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField();
        nameField.setPromptText("Nama fasilitas");

        ComboBox<String> typeField = new ComboBox<>();
        typeField.getItems().setAll(
                "Aula",
                "Laboratorium",
                "Olahraga",
                "Ruangan"
        );

        typeField.setEditable(true);
        typeField.setPromptText("Pilih atau ketik jenis");

        TextField capacityField = new TextField();
        capacityField.setPromptText("Contoh: 40");

        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Deskripsi fasilitas");
        descriptionField.setPrefRowCount(3);
        descriptionField.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));

        grid.add(new Label("Nama Fasilitas:"), 0, 0);
        grid.add(nameField, 1, 0);

        grid.add(new Label("Jenis:"), 0, 1);
        grid.add(typeField, 1, 1);

        grid.add(new Label("Kapasitas:"), 0, 2);
        grid.add(capacityField, 1, 2);

        grid.add(new Label("Deskripsi:"), 0, 3);
        grid.add(descriptionField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveButtonType);

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        String name = nameField.getText();
                        String type = typeField.getEditor().getText();
                        String capacityText = capacityField.getText();

                        if (name == null || name.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Nama fasilitas wajib diisi."
                            );
                        }

                        if (type == null || type.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Jenis fasilitas wajib diisi."
                            );
                        }

                        if (capacityText == null
                                || capacityText.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Kapasitas wajib diisi."
                            );
                        }

                        int capacity = Integer.parseInt(
                                capacityText.trim()
                        );

                        if (capacity <= 0) {
                            throw new IllegalArgumentException(
                                    "Kapasitas harus lebih dari 0."
                            );
                        }

                        Facility facility = facilityService.addFacility(
                                name.trim(),
                                type.trim(),
                                capacity,
                                descriptionField.getText()
                        );

                        if (loadFacilities()) {
                            feedbackLabel.setText(
                                    "Fasilitas berhasil ditambahkan. ID: "
                                            + facility.getId()
                            );
                        }

                    } catch (NumberFormatException e) {
                        event.consume();
                        showError(
                                "Kapasitas harus berupa angka."
                        );

                    } catch (RuntimeException e) {
                        event.consume();
                        showError(e.getMessage());
                    }
                }
        );

        dialog.showAndWait();
    }

    // EDIT FASILITAS

    private void showEditFacilityDialog(Facility selected) {
        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle("Edit Fasilitas");
        dialog.setHeaderText(
                "Ubah informasi fasilitas: " + selected.getName()
        );

        ButtonType saveButtonType = new ButtonType(
                "Simpan Perubahan",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField(selected.getName());

        ComboBox<String> typeField = new ComboBox<>();
        typeField.getItems().setAll(
                "Aula",
                "Laboratorium",
                "Olahraga",
                "Ruangan"
        );

        typeField.setEditable(true);
        typeField.setValue(selected.getType());
        typeField.getEditor().setText(selected.getType());

        TextField capacityField = new TextField(
                String.valueOf(selected.getCapacity())
        );

        TextArea descriptionField = new TextArea(
                selected.getDescription() == null
                        ? ""
                        : selected.getDescription()
        );

        descriptionField.setPrefRowCount(3);
        descriptionField.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));

        grid.add(new Label("Nama Fasilitas:"), 0, 0);
        grid.add(nameField, 1, 0);

        grid.add(new Label("Jenis:"), 0, 1);
        grid.add(typeField, 1, 1);

        grid.add(new Label("Kapasitas:"), 0, 2);
        grid.add(capacityField, 1, 2);

        grid.add(new Label("Deskripsi:"), 0, 3);
        grid.add(descriptionField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveButtonType);

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        String name = nameField.getText();
                        String type = typeField.getEditor().getText();
                        String capacityText = capacityField.getText();

                        if (name == null || name.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Nama fasilitas wajib diisi."
                            );
                        }

                        if (type == null || type.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Jenis fasilitas wajib diisi."
                            );
                        }

                        if (capacityText == null
                                || capacityText.isBlank()) {
                            throw new IllegalArgumentException(
                                    "Kapasitas wajib diisi."
                            );
                        }

                        int capacity = Integer.parseInt(
                                capacityText.trim()
                        );

                        if (capacity <= 0) {
                            throw new IllegalArgumentException(
                                    "Kapasitas harus lebih dari 0."
                            );
                        }

                        Facility updatedFacility = new Facility(
                                selected.getId(),
                                name.trim(),
                                type.trim(),
                                capacity,
                                selected.isActive(),
                                descriptionField.getText()
                        );

                        facilityService.updateFacility(updatedFacility);

                        if (loadFacilities()) {
                            feedbackLabel.setText(
                                    "Fasilitas ID " + selected.getId()
                                            + " berhasil diperbarui."
                            );
                        }

                    } catch (NumberFormatException e) {
                        event.consume();
                        showError(
                                "Kapasitas harus berupa angka."
                        );

                    } catch (RuntimeException e) {
                        event.consume();
                        showError(e.getMessage());
                    }
                }
        );

        dialog.showAndWait();
    }

    // DETAIL FASILITAS

    private void showFacilityDetail(Facility selected) {
        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle("Detail Fasilitas");
        dialog.setHeaderText(selected.getName());

        dialog.getDialogPane().getButtonTypes().add(
                ButtonType.CLOSE
        );

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));

        String status = selected.isActive()
                ? "Aktif"
                : "Nonaktif";

        Label description = new Label(
                selected.getDescription() == null
                        || selected.getDescription().isBlank()
                                ? "Tidak ada deskripsi."
                                : selected.getDescription()
        );

        description.setWrapText(true);
        description.setMaxWidth(350);

        grid.add(new Label("ID:"), 0, 0);
        grid.add(new Label(
                String.valueOf(selected.getId())
        ), 1, 0);

        grid.add(new Label("Nama:"), 0, 1);
        grid.add(new Label(selected.getName()), 1, 1);

        grid.add(new Label("Jenis:"), 0, 2);
        grid.add(new Label(selected.getType()), 1, 2);

        grid.add(new Label("Kapasitas:"), 0, 3);
        grid.add(new Label(
                selected.getCapacity() + " orang"
        ), 1, 3);

        grid.add(new Label("Status:"), 0, 4);
        grid.add(new Label(status), 1, 4);

        grid.add(new Label("Deskripsi:"), 0, 5);
        grid.add(description, 1, 5);

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait();
    }

    // NONAKTIFKAN FASILITAS

    private void showDeactivateConfirmation(Facility selected) {
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle(
                "Konfirmasi Nonaktifkan Fasilitas"
        );

        confirmation.setHeaderText(
                "Nonaktifkan " + selected.getName() + "?"
        );

        confirmation.setContentText(
                "Fasilitas ini tidak akan tersedia untuk peminjaman. "
                        + "Data tetap tersimpan di database."
        );

        ButtonType yesButton = new ButtonType(
                "Ya, Nonaktifkan",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType noButton = new ButtonType(
                "Batal",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmation.getButtonTypes().setAll(
                yesButton,
                noButton
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == yesButton) {
                try {
                    facilityService.deactivateFacility(
                            selected.getId()
                    );

                    if (loadFacilities()) {
                        feedbackLabel.setText(
                                selected.getName()
                                        + " berhasil dinonaktifkan."
                        );
                    }

                } catch (RuntimeException e) {
                    showError(e.getMessage());
                }
            }
        });
    }

    // AKTIFKAN KEMBALI FASILITAS

    private void showActivateConfirmation(Facility selected) {
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle(
                "Konfirmasi Aktifkan Fasilitas"
        );

        confirmation.setHeaderText(
                "Aktifkan kembali " + selected.getName() + "?"
        );

        confirmation.setContentText(
                "Fasilitas akan kembali tersedia untuk dipilih "
                        + "dalam proses peminjaman."
        );

        ButtonType yesButton = new ButtonType(
                "Ya, Aktifkan",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType noButton = new ButtonType(
                "Batal",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmation.getButtonTypes().setAll(
                yesButton,
                noButton
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == yesButton) {
                try {
                    facilityService.activateFacility(
                            selected.getId()
                    );

                    if (loadFacilities()) {
                        feedbackLabel.setText(
                                selected.getName()
                                        + " berhasil diaktifkan kembali."
                        );
                    }

                } catch (RuntimeException e) {
                    showError(e.getMessage());
                }
            }
        });
    }

    // PESAN ERROR

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Terjadi Kesalahan");
        alert.setHeaderText("Operasi tidak berhasil");

        alert.setContentText(
                message == null || message.isBlank()
                        ? "Terjadi kesalahan yang tidak diketahui."
                        : message
        );

        alert.showAndWait();
    }

    // LOAD DATA FASILITAS

    /**
     * Memuat ulang seluruh data fasilitas.
     *
     * @return true jika data berhasil dimuat, false jika gagal.
     */
    private boolean loadFacilities() {
        try {
            searchField.clear();

            typeFilter.setValue("Semua Jenis");
            typeFilter.getEditor().setText("Semua Jenis");

            statusFilter.setValue("Semua Status");

            List<Facility> facilities =
                    facilityService.getAllFacilities();

            facilityData.setAll(facilities);

            feedbackLabel.setText(
                    "Berhasil memuat "
                            + facilities.size()
                            + " fasilitas."
            );

            return true;

        } catch (RuntimeException e) {
            feedbackLabel.setText(
                    "Gagal memuat fasilitas: " + e.getMessage()
            );

            return false;
        }
    }

    // PENCARIAN DAN FILTER

    private void searchFacilities() {
        try {
            String keyword = searchField.getText();

            String selectedType = typeFilter.getEditor()
                    .getText().trim();

            String selectedStatus = statusFilter.getValue();

            List<Facility> facilities;

            // Pencarian berdasarkan nama.
            if (keyword != null && !keyword.isBlank()) {
                facilities = new ArrayList<>(
                        facilityService.searchFacilities(
                                keyword.trim()
                        )
                );
            } else {
                facilities = new ArrayList<>(
                        facilityService.getAllFacilities()
                );
            }

            // Filter berdasarkan jenis.
            if (selectedType != null
                    && !selectedType.isBlank()
                    && !selectedType.equalsIgnoreCase("Semua Jenis")) {

                facilities.removeIf(facility ->
                        !facility.getType().equalsIgnoreCase(selectedType)
                );
            }

            // Filter berdasarkan status.
            if ("Aktif".equals(selectedStatus)) {
                facilities.removeIf(
                        facility -> !facility.isActive()
                );

            } else if ("Nonaktif".equals(selectedStatus)) {
                facilities.removeIf(Facility::isActive);
            }

            facilityData.setAll(facilities);

            feedbackLabel.setText(
                    "Ditemukan " + facilities.size()
                            + " fasilitas."
            );

        } catch (RuntimeException e) {
            feedbackLabel.setText(
                    "Pencarian gagal: " + e.getMessage()
            );
        }
    }
}
