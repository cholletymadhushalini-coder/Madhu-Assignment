package measles.ui.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.data.DataPackException;
import measles.data.DataPackLoader;
import measles.model.EffectivenessSet;
import measles.study.InvalidConfigurationException;
import measles.study.OutbreakRun;
import measles.study.RunConfig;
import measles.study.Study;
import measles.study.StudyResult;
import measles.study.StudySummary;

/**
 * Optional graphical interface. It only reads settings, starts the same
 * {@link Study} the CLI uses on a background thread (SwingWorker), and draws the
 * immutable results. No simulation logic lives here.
 */
public final class MeaslesWindow extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final Color HEADER = new Color(0x0B, 0x4F, 0x6C);

    private final transient DataPack data;
    private final JComboBox<String> board;
    private final JSpinner runs = new JSpinner(new SpinnerNumberModel(100, 1, 10000, 10));
    private final JTextField seed = new JTextField("2026", 8);
    private final JSpinner p = new JSpinner(new SpinnerNumberModel(0.1625, 0.001, 1.0, 0.0025));
    private final JRadioButton setA = new JRadioButton("A (Perry)", true);
    private final JRadioButton setB = new JRadioButton("B (Uzicanin)");
    private final JCheckBox isolation = new JCheckBox("Case isolation");
    private final JCheckBox catchUp = new JCheckBox("Catch-up campaign");
    private final JSpinner coverage = new JSpinner(new SpinnerNumberModel(0.5, 0.0, 1.0, 0.05));
    private final JCheckBox fullySusceptible = new JCheckBox("Fully susceptible mode");
    private final JButton runOne = new JButton("Run board");
    private final JButton runAll = new JButton("Compare all 7 boards");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JLabel status = new JLabel("Ready. Data pack loaded.");
    private final ChartPanel curve = new ChartPanel();
    private final ChartPanel compare = new ChartPanel();
    private final ChartPanel ages = new ChartPanel();
    private final DefaultTableModel table = new DefaultTableModel(new Object[] {"Health board", "Susceptible",
        "P(outbreak)", "95% CI", "P(cap)", "Mean cases", "Median", "SD", "Min", "Max", "Median peak day"}, 0);
    private final JTabbedPane tabs = new JTabbedPane();

    public MeaslesWindow(DataPack data) {
        super("Measles Outbreak Simulator - Wales (CMP7001 PRAC1)");
        this.data = data;
        this.board = new JComboBox<>(data.boards().toArray(new String[0]));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(header(), BorderLayout.NORTH);
        add(controls(), BorderLayout.WEST);
        tabs.addTab("Epidemic curve", curve);
        tabs.addTab("Board comparison", compare);
        tabs.addTab("Age distribution", ages);
        JTable t = new JTable(table);
        t.setRowHeight(22);
        tabs.addTab("Summary table", new JScrollPane(t));
        add(tabs, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(8, 0));
        south.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
        progress.setStringPainted(true);
        south.add(status, BorderLayout.CENTER);
        south.add(progress, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
        compare.setEmptyMessage("Press 'Compare all 7 boards'");
        runOne.addActionListener(e -> startStudy(false));
        runAll.addActionListener(e -> startStudy(true));
        p.setEditor(new JSpinner.NumberEditor(p, "0.0000"));
        coverage.setEditor(new JSpinner.NumberEditor(coverage, "0.00"));
        catchUp.addActionListener(e -> coverage.setEnabled(catchUp.isSelected()));
        coverage.setEnabled(false);
        setSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
    }

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(HEADER);
        h.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel title = new JLabel("Measles outbreak risk in Welsh health boards");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel sub = new JLabel("Discrete-event simulation  |  one seed case  |  outbreak = attack rate >= 5% of susceptibles");
        sub.setForeground(new Color(0xCF, 0xE8, 0xF0));
        h.add(title, BorderLayout.NORTH);
        h.add(sub, BorderLayout.SOUTH);
        return h;
    }

    private JPanel controls() {
        JPanel c = new JPanel(new GridBagLayout());
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 8, 8, 4),
                BorderFactory.createTitledBorder("Run settings")));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        int y = 0;
        y = row(c, g, y, "Health board", board);
        y = row(c, g, y, "Runs (N)", runs);
        y = row(c, g, y, "Base seed", seed);
        y = row(c, g, y, "Transmission p", p);
        ButtonGroup bg = new ButtonGroup();
        bg.add(setA);
        bg.add(setB);
        JPanel sets = new JPanel();
        sets.add(setA);
        sets.add(setB);
        y = row(c, g, y, "Effectiveness", sets);
        y = row(c, g, y, "", isolation);
        y = row(c, g, y, "", catchUp);
        y = row(c, g, y, "Coverage c", coverage);
        y = row(c, g, y, "", fullySusceptible);
        g.gridx = 0;
        g.gridwidth = 2;
        g.gridy = y++;
        g.insets = new Insets(14, 6, 4, 6);
        c.add(runOne, g);
        g.gridy = y++;
        g.insets = new Insets(4, 6, 4, 6);
        c.add(runAll, g);
        g.gridy = y;
        g.weighty = 1;
        c.add(new JLabel(" "), g);
        return c;
    }

    private static int row(JPanel c, GridBagConstraints g, int y, String label, java.awt.Component field) {
        g.gridwidth = 1;
        g.gridy = y;
        g.gridx = 0;
        g.weightx = 0;
        c.add(new JLabel(label), g);
        g.gridx = 1;
        g.weightx = 1;
        c.add(field, g);
        return y + 1;
    }

    private RunConfig readSettings() throws InvalidConfigurationException {
        long s;
        try {
            s = Long.parseLong(seed.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidConfigurationException("Base seed must be a whole number, was '" + seed.getText() + "'");
        }
        return RunConfig.builder()
                .board((String) board.getSelectedItem())
                .runs((Integer) runs.getValue())
                .baseSeed(s)
                .transmissionProbability((Double) p.getValue())
                .effectivenessSet(setB.isSelected() ? EffectivenessSet.B : EffectivenessSet.A)
                .caseIsolation(isolation.isSelected())
                .catchUp(catchUp.isSelected())
                .catchUpCoverage((Double) coverage.getValue())
                .fullySusceptible(fullySusceptible.isSelected())
                .build();
    }

    private void startStudy(boolean allBoards) {
        RunConfig cfg;
        try {
            cfg = readSettings();
        } catch (InvalidConfigurationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid setting", JOptionPane.WARNING_MESSAGE);
            return;
        }
        runOne.setEnabled(false);
        runAll.setEnabled(false);
        progress.setValue(0);
        List<String> boards = allBoards ? data.boards() : List.of(cfg.getBoard());
        status.setText("Running " + cfg.getRuns() + " runs for " + boards.size() + " board(s)...");
        final RunConfig base = cfg;
        new SwingWorker<List<StudyResult>, Integer>() {
            @Override
            protected List<StudyResult> doInBackground() throws Exception {
                Study study = new Study(data);
                List<StudyResult> out = new ArrayList<>();
                int total = base.getRuns() * boards.size();
                for (int b = 0; b < boards.size(); b++) {
                    final int done = b * base.getRuns();
                    out.add(study.run(base.withBoard(boards.get(b)), OutbreakRun.Mode.FULL,
                            (c, t, r) -> publish(100 * (done + c) / total)));
                }
                return out;
            }

            @Override
            protected void process(List<Integer> chunks) {
                progress.setValue(chunks.get(chunks.size() - 1));
            }

            @Override
            protected void done() {
                runOne.setEnabled(true);
                runAll.setEnabled(true);
                try {
                    show(get(), allBoards);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    status.setText("Run failed");
                    JOptionPane.showMessageDialog(MeaslesWindow.this, e.getCause().getMessage(), "Simulation error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void show(List<StudyResult> results, boolean allBoards) {
        progress.setValue(100);
        long ms = results.stream().mapToLong(StudyResult::getElapsedMillis).sum();
        StudyResult first = results.get(0);
        StudySummary s = first.getSummary();
        status.setText(String.format(Locale.ROOT, "Done in %.1f s. %s: P(outbreak) = %.2f, mean cases = %.1f",
                ms / 1000.0, s.getBoard(), s.outbreakProportion(), s.getMeanCases()));
        table.setRowCount(0);
        for (StudyResult r : results) {
            StudySummary m = r.getSummary();
            table.addRow(new Object[] {m.getBoard(), String.format(Locale.ROOT, "%,.0f", m.getMeanSusceptible()),
                String.format(Locale.ROOT, "%.3f", m.outbreakProportion()),
                String.format(Locale.ROOT, "%.3f-%.3f", m.getOutbreakCiLow(), m.getOutbreakCiHigh()),
                String.format(Locale.ROOT, "%.3f", m.capProportion()), String.format(Locale.ROOT, "%.1f", m.getMeanCases()),
                String.format(Locale.ROOT, "%.1f", m.getMedianCases()), String.format(Locale.ROOT, "%.1f", m.getSdCases()),
                String.format(Locale.ROOT, "%.0f", m.getMinCases()), String.format(Locale.ROOT, "%.0f", m.getMaxCases()),
                String.format(Locale.ROOT, "%.1f", m.getMedianPeakDay())});
        }
        StudyResult shown = results.get(0);
        if (allBoards) {
            List<ChartPanel.Bar> bars = new ArrayList<>();
            for (StudyResult r : results) {
                StudySummary m = r.getSummary();
                bars.add(new ChartPanel.Bar(m.getBoard(), m.outbreakProportion(), m.getOutbreakCiLow(), m.getOutbreakCiHigh()));
            }
            compare.showBars("Probability of an outbreak from one case (whiskers: 95% Wilson interval)",
                    "P(outbreak)", bars, true);
        }
        int last = 0;
        for (var r : shown.getRuns()) {
            last = Math.max(last, r.getDuration() + 10);
        }
        last = Math.min(Math.max(last, 40), shown.getConfig().getMaxDays());
        double[] trueCurve = java.util.Arrays.copyOf(shown.meanCurve(false), last + 1);
        double[] detCurve = java.util.Arrays.copyOf(shown.meanCurve(true), last + 1);
        curve.showLines("Mean new cases per day over " + shown.getRuns().size() + " runs - " + shown.getConfig().getBoard(),
                "Day", "New cases per day (mean)", List.of(new ChartPanel.Series("True new cases (exposed)", trueCurve),
                        new ChartPanel.Series("Detected rash cases", detCurve)));
        List<ChartPanel.Bar> ageBars = new ArrayList<>();
        long total = shown.getSummary().getCasesByBand().values().stream().mapToLong(Long::longValue).sum();
        for (AgeBand b : AgeBand.values()) {
            long n = shown.getSummary().getCasesByBand().get(b);
            ageBars.add(new ChartPanel.Bar(b.label(), total == 0 ? 0 : (double) n / total, 0, 0));
        }
        ages.showBars("Share of all cases by age band - " + shown.getConfig().getBoard(), "Share of cases", ageBars, true);
        tabs.setSelectedIndex(allBoards ? 1 : 0);
    }

    /** Loads the data pack and opens the window on the event dispatch thread. */
    public static void launch(Path dataDir) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // keep the default look and feel
        }
        DataPack pack;
        try {
            pack = new DataPackLoader().load(dataDir);
        } catch (DataPackException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Data pack error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new MeaslesWindow(pack).setVisible(true));
    }
}
