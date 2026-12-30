package com.campusbook.ui;

import com.campusbook.model.Booking;
import com.campusbook.model.Facility;
import com.campusbook.model.Lecturer;
import com.campusbook.model.Student;
import com.campusbook.model.User;
import com.campusbook.service.BookingService;
import com.campusbook.service.FacilityService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Form pengajuan peminjaman fasilitas oleh mahasiswa.
 *
 * Modul Booking & Approval.
 * Menggunakan FacilityService untuk memperoleh fasilitas aktif
 * dan BookingService untuk validasi serta penyimpanan pengajuan.
 */
public class BookingView extends VBox {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final BookingService bookingService;
    private final FacilityService facilityService;
    private final User requester;
    private final Runnable onBack;

    private final ComboBox<Facility> facilityCombo =
            new ComboBox<>();

    private final DatePicker startDatePicker =
            new DatePicker(LocalDate.now());

    private final TextField startTimeField =
            new TextField();

    private final DatePicker endDatePicker =
            new DatePicker(LocalDate.now());

    private final TextField endTimeField =
            new TextField();

    private final CheckBox makeupClassCheck =
            new CheckBox("Mata Kuliah Pengganti");

    private final CheckBox academicConfirmCheck =
            new CheckBox("Saya sudah mengonfirmasi jadwal ini ke Bagian Akademik");

    private final Label facilityDescriptionLabel =
            new Label("Pilih fasilitas untuk melihat deskripsi.");

    private final Label feedbackLabel =
            new Label();

    private final Button submitButton =
            new Button("Ajukan Peminjaman");

    public BookingView(
            BookingService bookingService,
            FacilityService facilityService,
            User requester,
            Runnable onBack) {

        if (bookingService == null) {
            throw new IllegalArgumentException(
                    "BookingService tidak boleh null."
            );
        }

        if (facilityService == null) {
            throw new IllegalArgumentException(
                    "FacilityService tidak boleh null."
            );
        }

        if (requester == null || (!(requester instanceof Student) && !(requester instanceof Lecturer))) {
            throw new IllegalArgumentException(
                    "Data peminjam harus bertipe Mahasiswa (Student) atau Dosen (Lecturer)."
            );
        }

        this.bookingService = bookingService;
        this.facilityService = facilityService;
        this.requester = requester;
        this.onBack = onBack != null ? onBack : () -> {
        };

        setSpacing(16);
        setPadding(new Insets(24));
        setAlignment(Pos.TOP_LEFT);

        startTimeField.setPromptText("Contoh: 09:00");
        endTimeField.setPromptText("Contoh: 11:00");

        facilityCombo.setMaxWidth(Double.MAX_VALUE);
        facilityCombo.setPromptText("Pilih fasilitas");

        configureFacilityConverter();
        configureFacilitySelection();

        getChildren().addAll(
                createHeader(),
                createBookingForm(),
                facilityDescriptionLabel,
                createActionButtons(),
                feedbackLabel
        );

        loadActiveFacilities();
    }

    private HBox createHeader() {
        Label title = new Label("Pengajuan Peminjaman Fasilitas");

        title.setStyle(
                "-fx-font-size: 20px;" +
                "-fx-font-weight: bold;"
        );

        Button backButton = new Button("Kembali");
        backButton.setOnAction(event -> onBack.run());

        HBox header = new HBox(12, title, backButton);
        header.setAlignment(Pos.CENTER_LEFT);

        return header;
    }

    private GridPane createBookingForm() {
        GridPane grid = new GridPane();

        grid.setHgap(12);
        grid.setVgap(14);

        Label requesterLabel = new Label(
                (requester instanceof Lecturer ? "Dosen: " : "Mahasiswa: ") + requester.getName()
        );

        Label identityLabel = new Label(
                (requester instanceof Lecturer)
                        ? "NIP: " + ((Lecturer) requester).getNip()
                        : "NIM: " + ((Student) requester).getNim()
        );

        grid.add(requesterLabel, 0, 0, 2, 1);
        grid.add(identityLabel, 0, 1, 2, 1);

        grid.add(new Label("Fasilitas:"), 0, 2);
        grid.add(facilityCombo, 1, 2);

        grid.add(new Label("Tanggal mulai:"), 0, 3);
        grid.add(startDatePicker, 1, 3);

        grid.add(new Label("Jam mulai:"), 0, 4);
        grid.add(startTimeField, 1, 4);

        grid.add(new Label("Tanggal selesai:"), 0, 5);
        grid.add(endDatePicker, 1, 5);

        grid.add(new Label("Jam selesai:"), 0, 6);
        grid.add(endTimeField, 1, 6);

        if (requester instanceof Lecturer) {
            academicConfirmCheck.setDisable(true);
            makeupClassCheck.selectedProperty().addListener((obs, oldVal, isMakeup) -> {
                academicConfirmCheck.setDisable(!isMakeup);
                if (!isMakeup) {
                    academicConfirmCheck.setSelected(false);
                }
            });
            grid.add(makeupClassCheck, 0, 7, 2, 1);
            grid.add(academicConfirmCheck, 0, 8, 2, 1);
        }

        startDatePicker.setMaxWidth(Double.MAX_VALUE);
        endDatePicker.setMaxWidth(Double.MAX_VALUE);
        startTimeField.setMaxWidth(Double.MAX_VALUE);
        endTimeField.setMaxWidth(Double.MAX_VALUE);

        return grid;
    }

    private HBox createActionButtons() {
        Button refreshButton =
                new Button("Muat Ulang Fasilitas");

        refreshButton.setOnAction(
                event -> loadActiveFacilities()
        );

        submitButton.setDefaultButton(true);
        submitButton.setOnAction(
                event -> handleSubmit()
        );

        HBox buttons = new HBox(
                10,
                refreshButton,
                submitButton
        );

        buttons.setAlignment(Pos.CENTER_LEFT);

        return buttons;
    }

    private void configureFacilityConverter() {
        facilityCombo.setConverter(
                new StringConverter<>() {

                    @Override
                    public String toString(Facility facility) {
                        if (facility == null) {
                            return "";
                        }

                        return facility.getName()
                                + " - "
                                + facility.getType()
                                + " (Kapasitas: "
                                + facility.getCapacity()
                                + ")";
                    }

                    @Override
                    public Facility fromString(String value) {
                        return null;
                    }
                }
        );
    }

    private void configureFacilitySelection() {
        facilityCombo.valueProperty().addListener(
                (observable, oldFacility, newFacility) -> {

                    if (newFacility == null) {
                        facilityDescriptionLabel.setText(
                                "Pilih fasilitas untuk melihat deskripsi."
                        );
                        return;
                    }

                    String description =
                            newFacility.getDescription();

                    facilityDescriptionLabel.setText(
                            description == null || description.isBlank()
                                    ? "Tidak ada deskripsi fasilitas."
                                    : description
                    );
                }
        );
    }

    /**
     * Mengambil fasilitas aktif melalui layanan milik modul Facility.
     * Tidak membuat atau mengelola data fasilitas secara mandiri.
     */
    private void loadActiveFacilities() {
        try {
            List<Facility> facilities =
                    facilityService.getActiveFacilities();

            facilityCombo.getItems().clear();

            if (facilities == null || facilities.isEmpty()) {
                feedbackLabel.setText(
                        "Belum ada fasilitas aktif yang tersedia."
                );
                return;
            }

            for (Facility facility : facilities) {
                if (facility != null && facility.isActive()) {
                    facilityCombo.getItems().add(facility);
                }
            }

            if (!facilityCombo.getItems().isEmpty()) {
                facilityCombo.getSelectionModel().selectFirst();

                feedbackLabel.setText(
                        "Daftar fasilitas aktif berhasil dimuat."
                );
            } else {
                feedbackLabel.setText(
                        "Belum ada fasilitas aktif yang tersedia."
                );
            }

        } catch (RuntimeException exception) {
            feedbackLabel.setText(
                    "Gagal memuat fasilitas: "
                            + exception.getMessage()
            );
        }
    }

    private void handleSubmit() {
        if (!requester.isLoggedIn()) {
            showError(
                    "Sesi pengguna tidak aktif. Silakan login kembali."
            );
            return;
        }

        if (requester instanceof Lecturer) {
            Lecturer lecturer = (Lecturer) requester;
            if (lecturer.requiresAcademicConfirmation(makeupClassCheck.isSelected())
                    && !academicConfirmCheck.isSelected()) {
                showError("Mata Kuliah Pengganti wajib mengonfirmasi jadwal ke Bagian Akademik terlebih dahulu.");
                return;
            }
        }

        Facility selectedFacility =
                facilityCombo.getValue();

        if (selectedFacility == null) {
            showError("Silakan pilih fasilitas terlebih dahulu.");
            return;
        }

        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        if (startDate == null || endDate == null) {
            showError("Tanggal mulai dan selesai wajib diisi.");
            return;
        }

        try {
            LocalTime startTime = LocalTime.parse(
                    startTimeField.getText().trim(),
                    TIME_FORMAT
            );

            LocalTime endTime = LocalTime.parse(
                    endTimeField.getText().trim(),
                    TIME_FORMAT
            );

            LocalDateTime start = LocalDateTime.of(
                    startDate,
                    startTime
            );

            LocalDateTime end = LocalDateTime.of(
                    endDate,
                    endTime
            );

            Booking booking = bookingService.createBooking(
                    requester,
                    selectedFacility,
                    start,
                    end
            );

            feedbackLabel.setText(
                    "Pengajuan berhasil dibuat. ID: "
                            + booking.getId()
                            + " | Status: "
                            + booking.getStatus()
            );

            startDatePicker.setValue(LocalDate.now());
            endDatePicker.setValue(LocalDate.now());
            startTimeField.clear();
            endTimeField.clear();

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void showError(String message) {
        feedbackLabel.setText(
                message == null || message.isBlank()
                        ? "Terjadi kesalahan saat mengajukan peminjaman."
                        : message
        );
    }
}
