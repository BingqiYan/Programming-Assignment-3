package edu.adelaide.fir3;

import edu.adelaide.fir3.model.LatLng;
import edu.adelaide.fir3.model.PositionEvent;
import edu.adelaide.fir3.util.GeoUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Ellipse2D;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class Gui {
    private JFrame frame;
    private JPanel canvas;
    private JLabel status;

    private JButton playBtn, pauseBtn, resetBtn, openBtn, sourceBtn;
    private JSlider speedSlider; // 1~10x
    private JCheckBox showTrails;
    private JComboBox<String> filterCombo;

    // 渲染所需的状态
    private final Map<String, List<LatLng>> trails = new ConcurrentHashMap<>();
    private final Map<String, LatLng> latest = new ConcurrentHashMap<>();

    // 业务状态
    private final AppState app = new AppState();

    // 数据源：可在“模拟数据源 / 文件数据源”之间切换
    private DataSource dataSource;

    public Gui() {
        initUi();
        // 默认使用模拟数据源，保证即刻可演示
        useSimulatedSource();
    }

    private void initUi() {
        frame = new JFrame("FIR PA3 - Java GUI (Event-Driven) Satellite Viewer");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1100, 700);
        frame.setLayout(new BorderLayout());

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;

        playBtn = new JButton("Play");
        playBtn.addActionListener(e -> {
            app.playing = true;
            if (dataSource != null) dataSource.play();
        });
        controls.add(playBtn, c);

        c.gridy++;
        pauseBtn = new JButton("Pause");
        pauseBtn.addActionListener(e -> {
            app.playing = false;
            if (dataSource != null) dataSource.pause();
        });
        controls.add(pauseBtn, c);

        c.gridy++;
        JPanel speedPanel = new JPanel(new BorderLayout(5,0));
        speedPanel.add(new JLabel("Speed (x): "), BorderLayout.WEST);
        speedSlider = new JSlider(1, 10, 1);
        speedSlider.setMajorTickSpacing(1);
        speedSlider.setPaintTicks(true);
        speedSlider.setPaintLabels(true);
        speedPanel.add(speedSlider, BorderLayout.CENTER);
        controls.add(speedPanel, c);
        speedSlider.addChangeListener(e -> app.speed = speedSlider.getValue());

        c.gridy++;
        showTrails = new JCheckBox("Show Trails", true);
        showTrails.addActionListener((ActionEvent e) -> app.showTrails = showTrails.isSelected());
        controls.add(showTrails, c);

        c.gridy++;
        controls.add(new JLabel("Filter:"), c);

        c.gridy++;
        filterCombo = new JComboBox<>(new String[]{"All", "LEO", "MEO", "GEO"});
        filterCombo.addActionListener(e -> app.filter = (String) filterCombo.getSelectedItem());
        controls.add(filterCombo, c);

        c.gridy++;
        resetBtn = new JButton("Reset View");
        resetBtn.addActionListener(e -> {
            trails.clear();
            latest.clear();
            if (dataSource != null) dataSource.reset();
            canvas.repaint();
        });
        controls.add(resetBtn, c);

        c.gridy++;
        openBtn = new JButton("Open GPS File...");
        openBtn.addActionListener(e -> openFile());
        controls.add(openBtn, c);

        c.gridy++;
        sourceBtn = new JButton("Use Simulated Source");
        sourceBtn.addActionListener(e -> useSimulatedSource());
        controls.add(sourceBtn, c);

        frame.add(controls, BorderLayout.WEST);

        canvas = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                paintMap((Graphics2D) g);
            }
        };
        canvas.setBackground(Color.white);
        frame.add(canvas, BorderLayout.CENTER);

        status = new JLabel("Ready.");
        status.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        frame.add(status, BorderLayout.SOUTH);

        // 初始状态
        app.speed = speedSlider.getValue();
        app.filter = (String) filterCombo.getSelectedItem();
        app.showTrails = showTrails.isSelected();
    }

    private void openFile() {
        JFileChooser chooser = new JFileChooser(new File("."));
        int ret = chooser.showOpenDialog(frame);
        if (ret == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            useFileSource(f);
        }
    }

    private void useSimulatedSource() {
        // 关闭旧数据源
        if (dataSource != null) dataSource.close();

        // 创建模拟数据源
        dataSource = new SimulatedDataSource(app, this::onPosition, this::onFinished);
        sourceBtn.setText("Use Simulated Source (active)");
        status.setText("Source: Simulated");
    }

    private void useFileSource(File file) {
        if (dataSource != null) dataSource.close();

        // 尝试用 CSV 解析器（timestamp,lat,lon,alt）——如你的文件结构不同，见 CsvGpsDataSource 注释改解析
        dataSource = new CsvGpsDataSource(app, file, this::onPosition, this::onFinished);

        sourceBtn.setText("Use Simulated Source");
        status.setText("Source: File - " + file.getName());
    }

    private void onPosition(PositionEvent pe) {
        latest.put(pe.satelliteId, pe.latLng);
        trails.computeIfAbsent(pe.satelliteId, k -> Collections.synchronizedList(new ArrayList<>()));
        if (app.showTrails) {
            var list = trails.get(pe.satelliteId);
            list.add(pe.latLng);
            if (list.size() > 2000) list.remove(0);
        }
        status.setText(String.format(
            "src=%s  sat=%s  lat=%.4f  lng=%.4f  alt=%.0fm  speed=%dx  filter=%s  trails=%s",
            (dataSource instanceof CsvGpsDataSource ? "File" : "Sim"), pe.satelliteId, pe.latLng.lat, pe.latLng.lng,
            pe.altitudeMeters, app.speed, app.filter, app.showTrails ? "on" : "off"
        ));
        canvas.repaint();
    }

    private void onFinished() {
        app.playing = false;
    }

    private void paintMap(Graphics2D g2) {
        int w = canvas.getWidth(), h = canvas.getHeight();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(235,235,235));
        for (int lat = -60; lat <= 60; lat += 30) {
            int y = GeoUtil.latToY(lat, h);
            g2.drawLine(0, y, w, y);
        }
        for (int lng = -180; lng <= 180; lng += 30) {
            int x = GeoUtil.lngToX(lng, w);
            g2.drawLine(x, 0, x, h);
        }

        if (app.showTrails) {
            g2.setStroke(new BasicStroke(1.3f));
            g2.setColor(new Color(100,150,255,160));
            for (var e : trails.entrySet()) {
                var pts = e.getValue();
                for (int i = 1; i < pts.size(); i++) {
                    int x1 = GeoUtil.lngToX(pts.get(i-1).lng, w);
                    int y1 = GeoUtil.latToY(pts.get(i-1).lat, h);
                    int x2 = GeoUtil.lngToX(pts.get(i).lng, w);
                    int y2 = GeoUtil.latToY(pts.get(i).lat, h);
                    g2.drawLine(x1,y1,x2,y2);
                }
            }
        }

        g2.setColor(new Color(255,80,80));
        for (var e : latest.entrySet()) {
            int x = GeoUtil.lngToX(e.getValue().lng, w);
            int y = GeoUtil.latToY(e.getValue().lat, h);
            g2.fill(new Ellipse2D.Double(x-4, y-4, 8, 8));
            g2.drawString(e.getKey(), x+6, y-6);
        }
    }

    public void show() {
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
