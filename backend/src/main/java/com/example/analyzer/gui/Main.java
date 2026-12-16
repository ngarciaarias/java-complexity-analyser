package com.example.analyzer.gui;

import javafx.geometry.Bounds;
import javafx.stage.Popup;
import java.util.HashSet;
import java.util.Set;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import com.example.analyzer.output.ClassMetrics;
import com.example.analyzer.output.MethodMetrics;
import com.example.analyzer.output.RefactoringHint;
import com.example.analyzer.output.Report;
import com.example.analyzer.parsing.AnalysisRunner;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Main JavaFX entry point for the Java Complexity Analyzer.
 *
 * This version focuses on matching the HTML prototype layout more closely:
 * - dark top bar
 * - sidebar header with file/meta/sort sections
 * - light gray detail background
 * - metric tooltips
 * - decision points instead of estimated paths
 * - no exception paths row
 * - keeps Top 3 Most Complex section
 */
public class Main extends Application {

    // ── Colours ───────────────────────────────────────────────────────────
    private static final String PAGE_BG = "#F5F5F3";
    private static final String WHITE = "#FFFFFF";
    private static final String TOPBAR_BG = "#1A1A1A";
    private static final String TOPBAR_SUB = "#888888";
    private static final String BORDER = "#E5E5E3";
    private static final String BORDER_SOFT = "#F0F0EE";
    private static final String TEXT = "#1A1A1A";
    private static final String MUTED = "#888888";
    private static final String MUTED_2 = "#AAAAAA";
    private static final String ACCENT = "#3B82F6";
    private static final String ACCENT_LIGHT = "#EFF6FF";

    private static final String HIGH_BG = "#FEE2E2";
    private static final String HIGH_TEXT = "#991B1B";
    private static final String MED_BG = "#FEF3C7";
    private static final String MED_TEXT = "#92400E";
    private static final String LOW_BG = "#DCFCE7";
    private static final String LOW_TEXT = "#166534";

    private static final String HINT_BG = "#EFF6FF";
    private static final String HINT_BORDER = "#BFDBFE";
    private static final String HINT_TITLE = "#1D4ED8";
    private static final String HINT_BODY = "#3B82F6";
    private static final String HINT_TRIGGER = "#93C5FD";

    // ── State ─────────────────────────────────────────────────────────────
    private VBox detailPanel;
    private VBox methodListContainer;
    private Label sidebarFileLabel;
    private Label sidebarMetaLabel;
    private Report currentReport;

    // Flat list of all methods across all classes, sorted by CC descending
    private final List<MethodEntry> allMethods = new ArrayList<>();

    record MethodEntry(MethodMetrics metrics, String className, List<RefactoringHint> hints) {}

    @Override
    public void start(Stage stage) {
        BorderPane page = new BorderPane();
        page.setStyle("-fx-background-color: " + PAGE_BG + ";");

        HBox topBar = buildTopBar();
        page.setTop(topBar);

        HBox appBody = new HBox();
        appBody.setStyle("-fx-background-color: " + PAGE_BG + ";");

        VBox sidebar = buildSidebar(stage);
        detailPanel = buildDetailPanel();

        ScrollPane detailScroll = new ScrollPane(detailPanel);
        detailScroll.setFitToWidth(true);
        detailScroll.setStyle("-fx-background-color: " + PAGE_BG + "; -fx-border-color: transparent;");
        detailScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        detailScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        HBox.setHgrow(detailScroll, Priority.ALWAYS);
        appBody.getChildren().addAll(sidebar, detailScroll);

        page.setCenter(appBody);

        Scene scene = new Scene(page, 1400, 900);
        stage.setTitle("Complexity Analyzer");
        stage.setScene(scene);
        stage.show();
        scene.getStylesheets().add("data:text/css," +
    ".colored-bar > .track { -fx-background-color: #E5E5E3; -fx-background-radius: 4; }" +
    ".colored-bar > .bar { -fx-background-radius: 4; -fx-background-insets: 0; }");
        showWelcome();
    }

    // ── Top bar ───────────────────────────────────────────────────────────
    private HBox buildTopBar() {
        HBox topBar = new HBox(12);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(12, 24, 12, 24));
        topBar.setStyle("-fx-background-color: " + TOPBAR_BG + ";");

        Label title = new Label("Complexity Analyzer");
        title.setTextFill(Color.WHITE);
        title.setFont(Font.font("System", FontWeight.SEMI_BOLD, 14));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        topBar.getChildren().addAll(title, spacer);
        return topBar;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────
    private VBox buildSidebar(Stage stage) {
        VBox sidebar = new VBox();
        sidebar.setPrefWidth(280);
        sidebar.setMinWidth(280);
        sidebar.setMaxWidth(280);
        sidebar.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-border-width: 0 1 0 0;"
        );

        VBox header = new VBox(2);
        header.setPadding(new Insets(16, 18, 16, 18));
        header.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-border-width: 0 0 1 0;"
        );

        sidebarFileLabel = new Label("No directory selected");
        sidebarFileLabel.setTextFill(Color.web(TEXT));
        sidebarFileLabel.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));

        sidebarMetaLabel = new Label("Choose a Java directory to analyze");
        sidebarMetaLabel.setTextFill(Color.web(MUTED));
        sidebarMetaLabel.setFont(Font.font("System", 11));

        Button openBtn = new Button("Open Java directory…");
        openBtn.setMaxWidth(Double.MAX_VALUE);
        openBtn.setFont(Font.font("System", 12));
        openBtn.setTextFill(Color.WHITE);
        openBtn.setPadding(new Insets(8, 12, 8, 12));
        openBtn.setStyle(
                "-fx-background-color: " + ACCENT + ";" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;"
        );

        openBtn.setOnAction(e -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Select Java source directory");
            File dir = chooser.showDialog(stage);
            if (dir != null) {
                runAnalysis(dir.toPath());
            }
        });

        header.getChildren().addAll(
            sidebarFileLabel,
            sidebarMetaLabel,
            spacer(12),
            openBtn
    );

        Label sortLabel = new Label("Sorted by cyclomatic complexity ↓");
        sortLabel.setPadding(new Insets(8, 18, 8, 18));
        sortLabel.setTextFill(Color.web("#555555"));
        sortLabel.setFont(Font.font("System", 11));
        sortLabel.setStyle(
                "-fx-background-color: #FAFAF8;" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-border-width: 0 0 1 0;"
        );

        methodListContainer = new VBox();
        methodListContainer.setStyle("-fx-background-color: " + WHITE + ";");

        ScrollPane listScroll = new ScrollPane(methodListContainer);
        listScroll.setFitToWidth(true);
        listScroll.setStyle("-fx-background-color: white; -fx-border-color: transparent;");
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(listScroll, Priority.ALWAYS);
        sidebar.getChildren().addAll(header, sortLabel, listScroll);
        return sidebar;
    }

    // ── Detail panel ──────────────────────────────────────────────────────
    private VBox buildDetailPanel() {
        VBox panel = new VBox();
        panel.setPadding(new Insets(24, 28, 24, 28));
        panel.setSpacing(20);
        panel.setStyle("-fx-background-color: " + PAGE_BG + ";");
        return panel;
    }

    private void showDetail(MethodEntry entry) {
        MethodMetrics m = entry.metrics();
        detailPanel.getChildren().clear();
        detailPanel.setAlignment(Pos.TOP_LEFT);

        VBox header = new VBox(4);
        Label methodName = new Label(m.methodName() + "()");
        methodName.setTextFill(Color.web(TEXT));
        methodName.setFont(Font.font("Monospace", FontWeight.BOLD, 18));

        Label loc = new Label(entry.className() + "  ·  " + m.loc() + " lines");
        loc.setTextFill(Color.web(MUTED));
        loc.setFont(Font.font("System", 12));

        header.getChildren().addAll(methodName, loc);

        int decisionPoints = m.branches() + m.loops();

        GridPane metricsRow = new GridPane();
        metricsRow.setHgap(12);
        metricsRow.setVgap(12);

        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(33.33);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(33.33);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setPercentWidth(33.33);
        metricsRow.getColumnConstraints().addAll(c1, c2, c3);

        metricsRow.add(buildMetricCard(
                "Cyclomatic complexity",
                String.valueOf(m.cyclomaticComplexity()),
                ccRiskLabel(m.cyclomaticComplexity()),
                "Counts the number of independent paths through this method. CC = E − N + 2. Higher means harder to test and understand. Above 10 is considered high risk."
        ), 0, 0);

        metricsRow.add(buildMetricCard(
                "Nesting depth",
                String.valueOf(m.depth()),
                "Max depth",
                "How many levels deep the control structures go inside each other. Each extra level makes the method harder to read at a glance."
        ), 1, 0);

        metricsRow.add(buildMetricCard(
                "Decision points",
                String.valueOf(decisionPoints),
                "Branches + loops",
                "Total branches + loops. Each decision point adds a new path the code can take, which directly contributes to cyclomatic complexity."
        ), 2, 0);

        Label section1 = buildSectionLabel("What's contributing to complexity");

        VBox breakdownPanel = buildPanel();
        int total = Math.max(m.branches() + m.loops(), 1);
        breakdownPanel.getChildren().addAll(
        buildBreakdownRow("if / else branches", m.branches(), total),
        buildBreakdownRow("loops", m.loops(), total)
        );

        
        Label section2 = buildSectionLabel("Refactoring suggestions");
        VBox hintPanel = buildPanel();


        Label section15 = buildSectionLabel("Highlighted source");
        VBox snippetPanel = buildSnippetPanel(entry);

        List<RefactoringHint> hints = entry.hints();
        if (hints == null || hints.isEmpty()) {
            Label noHints = new Label("No refactoring suggestions — this method has low complexity.");
            noHints.setFont(Font.font("System", 13));
            noHints.setTextFill(Color.web("#166534"));
            noHints.setWrapText(true);
            noHints.setPadding(new Insets(12, 14, 12, 14));
            noHints.setStyle(
                    "-fx-background-color: #F0FDF4;" +
                    "-fx-border-color: #BBF7D0;" +
                    "-fx-border-radius: 8;" +
                    "-fx-background-radius: 8;"
            );
            hintPanel.getChildren().add(noHints);
        } else {
            for (RefactoringHint hint : hints) {
                hintPanel.getChildren().add(buildSuggestionCard(hint));
            }
        }

        detailPanel.getChildren().addAll(header, metricsRow, section1, breakdownPanel, section15, snippetPanel, section2, hintPanel);
    }

    // ── Analysis ──────────────────────────────────────────────────────────
    private void runAnalysis(Path rootDir) {
        try {
            AnalysisRunner runner = new AnalysisRunner();
            currentReport = runner.run(rootDir);

            allMethods.clear();
            for (ClassMetrics cls : currentReport.classes()) {
                for (MethodMetrics m : cls.methods()) {
                    List<RefactoringHint> hints = currentReport.hintsForMethod(m.methodName());
                    allMethods.add(new MethodEntry(m, cls.className(), hints));
                }
            }

            allMethods.sort(
                    Comparator.comparingInt((MethodEntry e) -> e.metrics().cyclomaticComplexity()).reversed()
            );

            sidebarFileLabel.setText(rootDir.getFileName().toString());
            sidebarMetaLabel.setText(allMethods.size() + " methods · ranked by complexity");

            methodListContainer.getChildren().clear();

            if (allMethods.isEmpty()) {
                Label empty = new Label("No methods found.");
                empty.setPadding(new Insets(16));
                empty.setTextFill(Color.web(MUTED));
                methodListContainer.getChildren().add(empty);
                showWelcome();
                return;
            }

            int maxCC = allMethods.get(0).metrics().cyclomaticComplexity();

            Label top3 = buildSidebarSectionLabel("TOP 3 MOST COMPLEX");
            methodListContainer.getChildren().add(top3);

            for (int i = 0; i < allMethods.size(); i++) {
                if (i == 3) {
                    Label other = buildSidebarSectionLabel("OTHER METHODS");
                    methodListContainer.getChildren().add(other);
                }
                methodListContainer.getChildren().add(buildMethodRow(allMethods.get(i), maxCC, i == 0));
            }

            showDetail(allMethods.get(0));

        } catch (Exception ex) {
            showError("Analysis failed: " + ex.getMessage());
        }
    }

    // ── Sidebar method rows ───────────────────────────────────────────────
    private VBox buildMethodRow(MethodEntry entry, int maxCC, boolean selected) {
        
        MethodMetrics m = entry.metrics();

        VBox row = new VBox(6);
        row.setPadding(new Insets(12, 18, 12, 18));
        applyMethodRowStyle(row, selected);

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(m.methodName());
        name.setTextFill(Color.web(TEXT));
        name.setFont(Font.font("Monospace", FontWeight.BOLD, 13));
        HBox.setHgrow(name, Priority.ALWAYS);

        Label badge = buildCCBadge(m.cyclomaticComplexity());

        top.getChildren().addAll(name, badge);

        HBox barWrap = new HBox(8);
        barWrap.setAlignment(Pos.CENTER_LEFT);
        int cc = m.cyclomaticComplexity();
        double pct = maxCC > 0 ? (double) m.cyclomaticComplexity() / maxCC : 0;
        String barColor = cc > 10 ? "#EF4444" : cc > 5 ? "#F59E0B" : "#22C55E";

        ProgressBar bar = new ProgressBar(pct);
        bar.setPrefHeight(4);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        bar.setStyle("-fx-accent: " + barColor + ";");
        bar.getStyleClass().add("colored-bar");

        Label level = new Label(ccLevel(m.cyclomaticComplexity()));
        level.setTextFill(Color.web(MUTED_2));
        level.setFont(Font.font("System", 10));

        barWrap.getChildren().addAll(bar, level);

        row.getChildren().addAll(top, barWrap);

        row.setOnMouseClicked(e -> {
            for (var child : methodListContainer.getChildren()) {
                if (child instanceof VBox v) {
                    applyMethodRowStyle(v, false);
                }
            }
            applyMethodRowStyle(row, true);
            showDetail(entry);
        });

        row.setOnMouseEntered(e -> {
            if (!row.getStyle().contains(ACCENT_LIGHT)) {
                row.setStyle(
                        "-fx-background-color: #FAFAF8;" +
                        "-fx-border-color: " + BORDER_SOFT + ";" +
                        "-fx-border-width: 0 0 1 0;"
                );
            }
        });

        row.setOnMouseExited(e -> {
            if (!row.getStyle().contains(ACCENT_LIGHT)) {
                applyMethodRowStyle(row, false);
            }
        });

        return row;
    }

    private void applyMethodRowStyle(VBox row, boolean selected) {
        if (selected) {
            row.setStyle(
                    "-fx-background-color: " + ACCENT_LIGHT + ";" +
                    "-fx-border-color: " + BORDER_SOFT + " " + BORDER_SOFT + " " + BORDER_SOFT + " " + ACCENT + ";" +
                    "-fx-border-width: 0 0 1 3;"
            );
        } else {
            row.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-background-radius: 10;" +
                "-fx-border-radius: 10;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 4, 0, 0, 1);" +
                    "-fx-border-color: " + BORDER_SOFT + ";" +
                    "-fx-border-width: 0 0 1 0;"
            );
        }
    }

    // ── Welcome / error ───────────────────────────────────────────────────
    private void showWelcome() {
        detailPanel.getChildren().clear();
        detailPanel.setAlignment(Pos.CENTER);

        Label msg = new Label("Open a Java directory to start the analysis.");
        msg.setTextFill(Color.web(MUTED_2));
        msg.setFont(Font.font("System", 14));

        detailPanel.getChildren().add(msg);
    }

    private void showError(String message) {
        detailPanel.getChildren().clear();
        detailPanel.setAlignment(Pos.TOP_LEFT);

        Label msg = new Label(message);
        msg.setTextFill(Color.web(HIGH_TEXT));
        msg.setWrapText(true);
        msg.setFont(Font.font("System", 13));

        detailPanel.getChildren().add(msg);
    }

    // ── Builders ──────────────────────────────────────────────────────────
    private VBox buildPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(16, 18, 16, 18));
        panel.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-background-radius: 10;" +
                "-fx-border-radius: 10;"
        );
        return panel;
    }

    private VBox buildMetricCard(String label, String value, String sub, String tooltipText) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                "-fx-border-color: " + BORDER + ";" +
                "-fx-border-radius: 10;" +
                "-fx-background-radius: 10;"
        );
    
        HBox labelRow = new HBox(6);
        labelRow.setAlignment(Pos.CENTER_LEFT);
    
        Label lbl = new Label(label);
        lbl.setTextFill(Color.web(MUTED));
        lbl.setFont(Font.font("System", 11));
    
        Label tip = new Label("?");
        tip.setTextFill(Color.web("#666666"));
        tip.setFont(Font.font("System", FontWeight.BOLD, 10));
        tip.setAlignment(Pos.CENTER);
        tip.setMinSize(18, 18);
        tip.setPrefSize(18, 18);
        tip.setMaxSize(18, 18);
        tip.setStyle(
                "-fx-background-color: #E5E5E3;" +
                "-fx-background-radius: 20;" +
                "-fx-cursor: hand;"
        );
    
        Popup popup = buildInfoPopup(tooltipText);
    
        tip.setOnMouseClicked(e -> {
            if (popup.isShowing()) {
                popup.hide();
            } else {
                Bounds b = tip.localToScreen(tip.getBoundsInLocal());
                if (b != null) {
                    popup.show(tip, b.getMinX() - 20, b.getMaxY() + 6);
                }
            }
            e.consume();
        });
    
        labelRow.getChildren().addAll(lbl, tip);
    
        Label val = new Label(value);
        val.setTextFill(Color.web(TEXT));
        val.setFont(Font.font("System", FontWeight.BOLD, 26));
    
        Label subLabel = new Label(sub);
        subLabel.setTextFill(Color.web(MUTED));
        subLabel.setFont(Font.font("System", 11));
    
        card.getChildren().addAll(labelRow, val, subLabel);
        return card;
    }

    private Popup buildInfoPopup(String text) {
        Label content = new Label(text);
        content.setWrapText(true);
        content.setTextFill(Color.WHITE);
        content.setFont(Font.font("System", 12));
        content.setMaxWidth(220);
        content.setStyle(
                "-fx-background-color: #1A1A1A;" +
                "-fx-background-radius: 8;" +
                "-fx-padding: 10 12 10 12;"
        );
    
        StackPane root = new StackPane(content);
        root.setStyle("-fx-background-color: transparent;");
    
        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.setAutoFix(true);
        popup.getContent().add(root);
    
        return popup;
    }

    private HBox buildBreakdownRow(String name, int value, int max) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
    
        Label nameLabel = new Label(name);
        nameLabel.setTextFill(Color.web("#333333"));
        nameLabel.setFont(Font.font("System", 13));
        nameLabel.setMinWidth(130);
    
        ProgressBar bar = new ProgressBar(max > 0 ? (double) value / max : 0);
        bar.setPrefHeight(8);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        bar.setStyle("-fx-accent: " + ACCENT + ";");
        bar.getStyleClass().add("colored-bar"); // add this
    
        Label count = new Label(String.valueOf(value));
        count.setTextFill(Color.web(TEXT));
        count.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));
        count.setMinWidth(24);
        count.setAlignment(Pos.CENTER_RIGHT);
    
        row.getChildren().addAll(nameLabel, bar, count);
        return row;
    }

    private VBox buildSnippetPanel(MethodEntry entry) {
    MethodMetrics m = entry.metrics();
    VBox panel = new VBox(0);
    panel.setStyle(
            "-fx-background-color: #1E1E2E;" +
            "-fx-background-radius: 10;" +
            "-fx-padding: 16 18 16 18;"
    );

    try {
        java.nio.file.Path path = java.nio.file.Paths.get(m.filePath());
        List<String> allLines = java.nio.file.Files.readAllLines(path);

        int start = Math.max(0, m.startLine() - 1);
        int end   = Math.min(allLines.size(), start + m.loc());

        // collect dangerous line ranges from hints
        Set<Integer> highlightedLines = new HashSet<>();
        for (int i = start; i < end; i++) {
            String trimmed = allLines.get(i).trim();
        
            if (trimmed.startsWith("if ")       || trimmed.startsWith("if(") ||
                trimmed.startsWith("for ")      || trimmed.startsWith("for(") ||
                trimmed.startsWith("while ")    || trimmed.startsWith("while(") ||
                trimmed.startsWith("switch ")   || trimmed.startsWith("switch(") ||
                trimmed.startsWith("case ")     || trimmed.startsWith("case\t") ||
                trimmed.startsWith("default:")  ||
                trimmed.startsWith("} else")    || trimmed.startsWith("else ") ||
                trimmed.startsWith("catch ")    || trimmed.startsWith("catch(")) {
                highlightedLines.add(i + 1); // 1-indexed
            }
        }

        for (int i = start; i < end; i++) {
            int lineNumber = i + 1;
            String lineText = allLines.get(i);
            boolean isHighlighted = highlightedLines.contains(lineNumber);

            HBox lineRow = new HBox(12);
            lineRow.setAlignment(Pos.CENTER_LEFT);

            if (isHighlighted) {
                lineRow.setStyle("-fx-background-color: rgba(239,68,68,0.12);");
            }

            Label ln = new Label(String.valueOf(lineNumber));
            ln.setFont(Font.font("Monospace", 12));
            ln.setTextFill(isHighlighted ? Color.web("#EF4444") : Color.web("#585b70"));
            ln.setMinWidth(36);
            ln.setAlignment(Pos.CENTER_RIGHT);

            Label code = new Label(lineText);
            code.setFont(Font.font("Monospace", 12));
            code.setTextFill(isHighlighted ? Color.web("#F4A6A6") : Color.web("#cdd6f4"));

            lineRow.getChildren().addAll(ln, code);
            panel.getChildren().add(lineRow);
        }

    } catch (Exception e) {
        Label err = new Label("Could not load source: " + e.getMessage());
        err.setTextFill(Color.web("#585b70"));
        err.setFont(Font.font("System", 12));
        panel.getChildren().add(err);
    }

    return panel;
}

    private VBox buildSuggestionCard(RefactoringHint hint) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setStyle(
                "-fx-background-color: " + HINT_BG + ";" +
                "-fx-border-color: " + HINT_BORDER + ";" +
                "-fx-background-radius: 8;" +
                "-fx-border-radius: 8;"
        );

        Label title = new Label(formatHintTitle(hint.hintType().toString()));
        title.setTextFill(Color.web(HINT_TITLE));
        title.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));

        Label body = new Label(hint.message());
        body.setTextFill(Color.web(HINT_BODY));
        body.setWrapText(true);
        body.setFont(Font.font("System", 12));

        Label trigger = new Label("Triggered by: " + hint.triggeringMetric());
        trigger.setTextFill(Color.web(HINT_TRIGGER));
        trigger.setFont(Font.font("System", 11));

        card.getChildren().addAll(title, body, trigger);
        return card;
    }

    private Label buildSidebarSectionLabel(String text) {
        Label label = new Label("  " + text);
        label.setTextFill(Color.web(MUTED_2));
        label.setFont(Font.font("System", FontWeight.BOLD, 10));
        label.setPadding(new Insets(10, 0, 4, 0));
        return label;
    }

    private Label buildSectionLabel(String text) {
        Label label = new Label(text);
        label.setTextFill(Color.web(MUTED));
        label.setFont(Font.font("System", FontWeight.BOLD, 11));
        return label;
    }

    private Label buildCCBadge(int cc) {
        Label badge = new Label("CC " + cc);
        badge.setFont(Font.font("System", FontWeight.BOLD, 11));
        badge.setPadding(new Insets(2, 8, 2, 8));
        badge.setStyle("-fx-background-radius: 20;");

        if (cc > 10) {
            badge.setStyle(badge.getStyle() + "-fx-background-color: " + HIGH_BG + ";");
            badge.setTextFill(Color.web(HIGH_TEXT));
        } else if (cc > 5) {
            badge.setStyle(badge.getStyle() + "-fx-background-color: " + MED_BG + ";");
            badge.setTextFill(Color.web(MED_TEXT));
        } else {
            badge.setStyle(badge.getStyle() + "-fx-background-color: " + LOW_BG + ";");
            badge.setTextFill(Color.web(LOW_TEXT));
        }
        return badge;
    }

    private String getCCBarStyle(int cc) {
        String color = cc > 10 ? "#EF4444" : cc > 5 ? "#F59E0B" : "#22C55E";
        return "-fx-accent: " + color + ";";
    }

    private String ccRiskLabel(int cc) {
        if (cc > 10) return "High risk";
        if (cc > 5) return "Moderate risk";
        return "Low risk";
    }

    private String ccLevel(int cc) {
        if (cc > 10) return "High";
        if (cc > 5) return "Moderate";
        return "Low";
    }

    private String formatHintTitle(String raw) {
        return raw.replace("_", " ").toLowerCase()
                .replaceFirst("^.", raw.substring(0, 1).toUpperCase());
    }

    private Region spacer(double height) {
        Region r = new Region();
        r.setMinHeight(height);
        return r;
    }

 public static void main(String[] args) {
        launch(args);
    }
}