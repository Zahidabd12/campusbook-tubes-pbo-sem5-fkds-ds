package com.campusbook.ui;

import com.campusbook.model.Admin;
import com.campusbook.model.Lecturer;
import com.campusbook.model.Student;
import com.campusbook.model.User;
import com.campusbook.service.ApiClient;
import com.campusbook.service.AuthService;
import com.campusbook.service.BookingRepository;
import com.campusbook.service.BookingService;
import com.campusbook.service.FacilityService;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

/**
 * JavaFX Login Screen & Role-Based Dashboard Preview for CampusBook.
 * Modul Autentikasi dan Pengguna — Zahid Abdullah Nur Mukhlihsin.
 */
public class LoginApp extends Application {
        private static final String DEFAULT_API_URL = "http://localhost/campusbook-api";

        private Stage primaryStage;
        private AuthService authService;
        private LoginController loginController;
        private FacilityService facilityService;
        private BookingRepository bookingRepository;
        private BookingService bookingService;

        @Override
        public void start(Stage stage) {
                this.primaryStage = stage;
                ApiClient apiClient = new ApiClient(DEFAULT_API_URL);

                this.authService = new AuthService(apiClient, false);
                this.facilityService = new FacilityService(apiClient);

                this.bookingRepository = new BookingRepository(
                        apiClient,
                        authService.isUseRemoteApi(),
                        true
                );

                this.bookingService = new BookingService(bookingRepository);

                this.loginController = new LoginController(authService);

                stage.setTitle("CampusBook - Sistem Peminjaman Fasilitas Kampus");
                showLoginScene();
                stage.show();
        }

        private void showLoginScene() {
                VBox root = new VBox(16);
                root.setAlignment(Pos.CENTER);
                root.setPadding(new Insets(32));
                root.setStyle("-fx-background-color: #F1F5F9;");

                VBox card = new VBox(14);
                card.setMaxWidth(400);
                card.setPadding(new Insets(28));
                card.setStyle(
                                "-fx-background-color: #FFFFFF;" +
                                                "-fx-background-radius: 12;" +
                                                "-fx-border-color: #CBD5E1;" +
                                                "-fx-border-radius: 12;");

                Label titleLabel = new Label("CAMPUSBOOK");
                titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
                titleLabel.setTextFill(Color.web("#1E293B"));

                Label subtitleLabel = new Label("Masuk untuk meminjam atau mengelola fasilitas kampus");
                subtitleLabel.setFont(Font.font("System", 12));
                subtitleLabel.setTextFill(Color.web("#64748B"));
                subtitleLabel.setWrapText(true);

                Label emailLabel = new Label("Email Kampus");
                emailLabel.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));
                TextField emailField = new TextField();
                emailField.setPromptText("contoh: zahid@campusbook.ac.id");
                emailField.setPrefHeight(38);

                Label passwordLabel = new Label("Password");
                passwordLabel.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));
                PasswordField passwordField = new PasswordField();
                passwordField.setPromptText("Minimal 6 karakter");
                passwordField.setPrefHeight(38);

                CheckBox remoteApiCheck = new CheckBox("Gunakan Backend PHP API (" + DEFAULT_API_URL + ")");
                remoteApiCheck.setSelected(authService.isUseRemoteApi());
                remoteApiCheck.setTextFill(Color.web("#475569"));
                remoteApiCheck.setOnAction(e -> {
                    boolean useRemoteApi = remoteApiCheck.isSelected();

                    authService.setUseRemoteApi(useRemoteApi);
                    bookingRepository.setUseRemoteApi(useRemoteApi);
                });

                Label feedbackLabel = new Label();
                feedbackLabel.setWrapText(true);
                feedbackLabel.setFont(Font.font("System", 12));

                Button loginButton = new Button("Masuk");
                loginButton.setMaxWidth(Double.MAX_VALUE);
                loginButton.setPrefHeight(40);
                loginButton.setStyle(
                                "-fx-background-color: #2563EB;" +
                                                "-fx-text-fill: white;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-background-radius: 8;" +
                                                "-fx-cursor: hand;");

                Runnable submitAction = () -> {
                        LoginController.LoginResult result = loginController.handleLogin(
                                        emailField.getText(), passwordField.getText());
                        if (result.isSuccess()) {
                                feedbackLabel.setTextFill(Color.web("#15803D"));
                                feedbackLabel.setText(result.getMessage());
                                showDashboardScene(result.getUser());
                        } else {
                                feedbackLabel.setTextFill(Color.web("#DC2626"));
                                feedbackLabel.setText(result.getMessage());
                        }
                };

                loginButton.setOnAction(e -> submitAction.run());
                passwordField.setOnAction(e -> submitAction.run());

                Label demoHint = new Label(
                                "Akun Demo Lokal:\n" +
                                                "Mahasiswa: zahid@campusbook.ac.id / student123\n" +
                                                "Dosen: dosen@campusbook.ac.id / dosen123\n" +
                                                "Admin: admin@campusbook.ac.id / admin123");
                demoHint.setFont(Font.font("System", 11));
                demoHint.setTextFill(Color.web("#64748B"));
                demoHint.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 10; -fx-background-radius: 8;");

                card.getChildren().addAll(
                                titleLabel,
                                subtitleLabel,
                                new Separator(),
                                emailLabel,
                                emailField,
                                passwordLabel,
                                passwordField,
                                remoteApiCheck,
                                feedbackLabel,
                                loginButton,
                                demoHint);

                root.getChildren().add(card);
                primaryStage.setScene(new Scene(root, 520, 600));
        }

        private void showDashboardScene(User user) {
                VBox root = new VBox(16);
                root.setPadding(new Insets(28));
                root.setStyle("-fx-background-color: #F8FAFC;");

                HBox header = new HBox(12);
                header.setAlignment(Pos.CENTER_LEFT);

                String roleTitle = (user instanceof Admin)
                                ? "Dashboard Admin"
                                : (user instanceof Lecturer)
                                                ? "Dashboard Dosen"
                                                : "Dashboard Mahasiswa";
                Label title = new Label("CampusBook - " + roleTitle);
                title.setFont(Font.font("System", FontWeight.BOLD, 20));
                title.setTextFill(Color.web("#0F172A"));

                Button logoutButton = new Button("Logout");
                logoutButton.setStyle(
                                "-fx-background-color: #EF4444;" +
                                                "-fx-text-fill: white;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-background-radius: 6;" +
                                                "-fx-cursor: hand;");
                logoutButton.setOnAction(e -> {
                        loginController.handleLogout(user);
                        showLoginScene();
                });

                header.getChildren().addAll(title, logoutButton);

                VBox profileBox = new VBox(6);
                profileBox.setPadding(new Insets(16));
                profileBox.setStyle(
                                "-fx-background-color: white;" +
                                                "-fx-background-radius: 10;" +
                                                "-fx-border-color: #E2E8F0;" +
                                                "-fx-border-radius: 10;");

                String identityLine = (user instanceof Student)
                                ? "NIM: " + ((Student) user).getNim()
                                : (user instanceof Lecturer)
                                                ? "NIP: " + ((Lecturer) user).getNip()
                                                : (user instanceof Admin)
                                                                ? "NIP: " + ((Admin) user).getNip()
                                                                : "";

                profileBox.getChildren().addAll(
                                new Label("Nama: " + user.getName()),
                                new Label("Email: " + user.getEmail()),
                                new Label("Peran (Role): " + user.getRole()),
                                new Label(identityLine));

                VBox accessBox = new VBox(8);
                accessBox.setPadding(new Insets(16));
                accessBox.setStyle(
                                "-fx-background-color: white;" +
                                                "-fx-background-radius: 10;" +
                                                "-fx-border-color: #E2E8F0;" +
                                                "-fx-border-radius: 10;");

                Label accessHeader = new Label("Verifikasi Hak Akses (Role-Based Access Control):");
                accessHeader.setFont(Font.font("System", FontWeight.BOLD, 14));

                Label bookingAccess = new Label("Ajukan & Batalkan Peminjaman: "
                                + (authService.canCreateBooking(user) ? "DIIZINKAN" : "DITOLAK"));
                Label facilityAccess = new Label("Kelola Data Fasilitas: "
                                + (authService.canManageFacilities(user) ? "DIIZINKAN" : "DITOLAK"));
                Label approvalAccess = new Label("Setujui / Tolak Peminjaman: "
                                + (authService.canApproveOrRejectBooking(user) ? "DIIZINKAN" : "DITOLAK"));

                accessBox.getChildren().addAll(accessHeader, bookingAccess, facilityAccess, approvalAccess);

                root.getChildren().addAll(
                                header,
                                new Separator(),
                                profileBox,
                                accessBox);

                // Tombol mahasiswa & dosen untuk mengajukan peminjaman.
                if ((user instanceof Student || user instanceof Lecturer) && authService.canCreateBooking(user)) {

                        Button bookingButton = new Button("Ajukan Peminjaman");
                        bookingButton.setMaxWidth(Double.MAX_VALUE);
                        bookingButton.setPrefHeight(40);
                        bookingButton.setStyle(
                                        "-fx-background-color: #2563EB;" +
                                                        "-fx-text-fill: white;" +
                                                        "-fx-font-weight: bold;" +
                                                        "-fx-background-radius: 8;" +
                                                        "-fx-cursor: hand;");

                        bookingButton.setOnAction(e -> {
                                BookingView view = new BookingView(
                                                bookingService,
                                                facilityService,
                                                user,
                                                () -> showDashboardScene(user));

                                primaryStage.setScene(new Scene(view, 900, 650));
                        });

                        root.getChildren().add(bookingButton);
                }

                // Tombol admin untuk membuka persetujuan peminjaman.
                if (user instanceof Admin && authService.canApproveOrRejectBooking(user)) {

                        Button approvalButton = new Button("Persetujuan Peminjaman");
                        approvalButton.setMaxWidth(Double.MAX_VALUE);
                        approvalButton.setPrefHeight(40);
                        approvalButton.setStyle(
                                        "-fx-background-color: #16A34A;" +
                                                        "-fx-text-fill: white;" +
                                                        "-fx-font-weight: bold;" +
                                                        "-fx-background-radius: 8;" +
                                                        "-fx-cursor: hand;");

                        approvalButton.setOnAction(e -> {
                                BookingApprovalView view = new BookingApprovalView(
                                                bookingService,
                                                (Admin) user,
                                                () -> showDashboardScene(user));

                                primaryStage.setScene(new Scene(view, 900, 650));
                        });

                        root.getChildren().add(approvalButton);
                }

                // Tombol khusus Admin untuk membuka Facility Management.
                if (authService.canManageFacilities(user)) {

                        Button manageFacilitiesButton = new Button("Kelola Fasilitas");

                        manageFacilitiesButton.setMaxWidth(
                                        Double.MAX_VALUE);

                        manageFacilitiesButton.setPrefHeight(40);

                        manageFacilitiesButton.setStyle(
                                        "-fx-background-color: #2563EB;" +
                                                        "-fx-text-fill: white;" +
                                                        "-fx-font-weight: bold;" +
                                                        "-fx-background-radius: 8;" +
                                                        "-fx-cursor: hand;");

                        manageFacilitiesButton.setOnAction(e -> {

                                FacilityManagementView view = new FacilityManagementView(
                                                facilityService,
                                                () -> showDashboardScene(user));

                                primaryStage.setScene(
                                                new Scene(view, 900, 600));
                        });

                        root.getChildren().add(manageFacilitiesButton);
                }
                primaryStage.setScene(new Scene(root, 580, 480));

        }

        public static void main(String[] args) {
                launch(args);
        }
}
