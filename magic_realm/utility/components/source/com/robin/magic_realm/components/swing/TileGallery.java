package com.robin.magic_realm.components.swing;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.swing.*;

import com.robin.game.objects.GameData;
import com.robin.game.objects.GameObject;
import com.robin.general.swing.IconFactory;
import com.robin.magic_realm.components.*;
import com.robin.magic_realm.components.utility.RealmLoader;
import com.robin.magic_realm.components.wrapper.GameWrapper;

/**
 * Developer tool for tuning path arcs: every standard-art tile, unrotated, with its
 * paths drawn over the artwork.  Run from the repository root so that the loose
 * data/MagicRealmData.xml is read (and re-read on reload) instead of the jar's copy.
 *
 * Keys: E normal/enchanted, D solid lines or the game's dots, P paths on/off, R reload XML, +/- zoom.
 * With "--png <folder>" it writes one image per tile side and exits.
 *
 * Read only unless EDITABLE is set true: then a red dot can be dragged to move the icon,
 * and the change is written straight into the XML file.
 */
public class TileGallery extends JPanel {
	private static final int GAP = 8;
	/** Change to true to let dragging a red dot write to data/MagicRealmData.xml. */
	private static final boolean EDITABLE = false;

	private final ArrayList<TileComponent> tiles = new ArrayList<>();
	private final JLabel status = new JLabel("Point at a tile to see its position");
	private boolean enchanted = false;
	private boolean showPaths = true;
	private boolean dotted = false;
	private double zoom = 0.7;
	private JScrollPane scroll;
	private PathDetail dragged;
	private int draggedTile;

	private TileGallery() {
		load();
		MouseAdapter dragger = new MouseAdapter() {
			public void mousePressed(MouseEvent e) {
				grab(e);
			}
			public void mouseDragged(MouseEvent e) {
				drag(e.getPoint());
			}
			public void mouseReleased(MouseEvent e) {
				drop();
			}
		};
		addMouseListener(dragger);
		addMouseMotionListener(dragger);
		addMouseMotionListener(new MouseMotionAdapter() {
			public void mouseMoved(MouseEvent e) {
				showPosition(e.getPoint());
			}
		});
	}

	private void load() {
		RealmComponent.reset();
		GameWrapper.GAME_ID = null; // cached id belongs to the previously loaded data
		GameData data = new GameData();
		data.loadFromPath(RealmLoader.DATA_PATH);
		ArrayList<TileComponent> loaded = new ArrayList<>();
		for (GameObject go : new ArrayList<>(data.getGameObjects())) { // copy: wrapping a tile can add objects
			String folder = go.getThisAttribute("folder");
			if (go.hasThisAttribute("tile") && ("tiles".equals(folder) || "etiles".equals(folder))) {
				loaded.add((TileComponent) RealmComponent.getRealmComponent(go));
			}
		}
		if (loaded.isEmpty()) {
			throw new IllegalStateException("no tiles found in " + RealmLoader.DATA_PATH);
		}
		loaded.sort((a, b) -> a.getTileName().compareTo(b.getTileName()));
		tiles.clear(); // only now, so a failed reload keeps what was showing
		tiles.addAll(loaded);
	}

	private int cellWidth() {
		return (int) (TileComponent.TILE_WIDTH * zoom) + GAP;
	}

	private int cellHeight() {
		return (int) (TileComponent.TILE_HEIGHT * zoom) + GAP;
	}

	private int columns() {
		int width = scroll == null ? 1400 : scroll.getViewport().getWidth();
		return Math.max(1, width / cellWidth());
	}

	public Dimension getPreferredSize() {
		int columns = columns();
		return new Dimension(columns * cellWidth(), (tiles.size() + columns - 1) / columns * cellHeight());
	}

	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		int columns = columns();
		Rectangle clip = g.getClipBounds();
		for (int i = 0; i < tiles.size(); i++) {
			Rectangle cell = new Rectangle((i % columns) * cellWidth(), (i / columns) * cellHeight(), cellWidth(), cellHeight());
			if (!cell.intersects(clip)) continue;
			Graphics2D g2 = (Graphics2D) g.create();
			g2.translate(cell.x, cell.y);
			g2.scale(zoom, zoom);
			paintTile(g2, tiles.get(i));
			g2.dispose();
		}
	}

	private void paintTile(Graphics2D g, TileComponent tile) {
		int side = enchanted ? TileComponent.ENCHANTED_INDEX : TileComponent.NORMAL_INDEX;
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		ImageIcon art = IconFactory.findIcon(tile.getArtworkPath(side));
		g.drawImage(art.getImage(), 0, 0, null);
		if (showPaths) {
			for (PathDetail path : tile.getPaths(side)) {
				PathCurve curve = path.getCurve();
				if (dotted) {
					// As the game draws a planned move: dots of a fixed screen size, whatever the zoom
					Graphics2D screen = (Graphics2D) g.create();
					Shape shape = screen.getTransform().createTransformedShape(curve.toShape());
					screen.setTransform(new AffineTransform());
					screen.transform(screen.getDeviceConfiguration().getDefaultTransform()); // keep high-DPI scaling
					try {
						shape = screen.getTransform().createInverse().createTransformedShape(shape);
					}
					catch (NoninvertibleTransformException ex) {
						throw new IllegalStateException(ex);
					}
					screen.setColor(CenteredMapView.PLOT_PATH_COLOR);
					screen.setStroke(CenteredMapView.PLOT_PATH_STROKE);
					screen.draw(shape);
					screen.dispose();
				}
				else {
					g.setColor(Color.YELLOW);
					g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(curve.toShape());
				}
				// An edge path is only one tile's piece of a route, so its halfway point isn't where an icon goes
				if (!path.connectsToAnEdge()) {
					g.setColor(Color.RED);
					Point mid = curve.getIconPoint();
					g.fillOval(mid.x - 4, mid.y - 4, 9, 9);
				}
			}
		}
		String label = tile.getTileName() + (enchanted ? " (enchanted)" : "");
		g.setFont(new Font("Dialog", Font.BOLD, 20));
		g.setColor(Color.BLACK);
		g.drawString(label, 3, 21);
		g.setColor(Color.WHITE);
		g.drawString(label, 2, 20);
	}

	private int tileIndex(Point p) {
		int column = p.x / cellWidth();
		int index = p.y / cellHeight() * columns() + column;
		return column < columns() && index < tiles.size() ? index : -1;
	}

	private Point2D inTile(Point p, int index) {
		int columns = columns();
		return new Point2D.Double((p.x - index % columns * cellWidth()) / zoom, (p.y - index / columns * cellHeight()) / zoom);
	}

	private int side() {
		return enchanted ? TileComponent.ENCHANTED_INDEX : TileComponent.NORMAL_INDEX;
	}

	/** Picks up the red dot under the pointer; a double click puts it back to halfway. */
	private void grab(MouseEvent e) {
		dragged = null;
		int index = tileIndex(e.getPoint());
		if (!EDITABLE || !showPaths || index < 0) return;
		Point2D at = inTile(e.getPoint(), index);
		double nearest = 12 / zoom;
		for (PathDetail path : tiles.get(index).getPaths(side())) {
			if (path.connectsToAnEdge()) continue;
			double distance = at.distance(path.getCurve().getIconPoint());
			if (distance < nearest) {
				nearest = distance;
				dragged = path;
				draggedTile = index;
			}
		}
		if (dragged != null && e.getClickCount() == 2) {
			dragged.setMid(null);
			repaint();
			drop();
		}
	}

	private void drag(Point p) {
		if (dragged == null) return;
		double fraction = dragged.getCurve().nearestFraction(inTile(p, draggedTile));
		dragged.setMid(Math.max(0.05, Math.min(0.95, fraction)));
		status.setText(describe(tiles.get(draggedTile), dragged));
		repaint();
	}

	private void drop() {
		if (dragged == null) return;
		TileComponent tile = tiles.get(draggedTile);
		Double mid = dragged.getMid();
		if (mid != null && Math.abs(mid - 0.5) < 0.005) {
			mid = null;
		}
		try {
			saveMid(new File(RealmLoader.DATA_PATH), tile.getGameObject().getId(),
					enchanted ? tile.getDarkSideStat() : tile.getLightSideStat(), dragged.getNum(), mid);
			status.setText("Saved  " + describe(tile, dragged));
		}
		catch (Exception ex) {
			ex.printStackTrace();
			status.setText("NOT saved: " + ex.getMessage());
		}
		dragged = null;
	}

	private String describe(TileComponent tile, PathDetail path) {
		return tile.getTileName() + "  " + path.getFrom() + " - " + path.getTo() + "  icon at "
				+ (path.getMid() == null ? "halfway" : String.format("%.2f", path.getMid()));
	}

	/**
	 * Sets or (with null) removes one path_N_mid attribute, leaving the rest of the XML file exactly as it was.
	 */
	public static void saveMid(File file, long id, String block, int num, Double mid) throws IOException {
		String xml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1);
		int object = xml.indexOf("<GameObject id=\"" + id + "\"");
		int start = object < 0 ? -1 : xml.indexOf("<AttributeBlock blockName=\"" + block + "\"", object);
		int end = start < 0 ? -1 : xml.indexOf("</AttributeBlock>", start);
		if (end < 0 || start > xml.indexOf("</GameObject>", object)) {
			throw new IOException("couldn't find the " + block + " side of object " + id + " in " + file);
		}
		String key = "path_" + num + "_";
		String body = xml.substring(start, end).replaceAll("[ \t]*<attribute " + key + "mid=\"[^\"]*\" />\r?\n", "");
		if (mid != null) {
			Matcher type = Pattern.compile("([ \t]*)<attribute " + key + "type=\"[^\"]*\" />(\r?\n)").matcher(body);
			if (!type.find()) {
				throw new IOException("couldn't find path " + num + " of object " + id);
			}
			String line = type.group(1) + "<attribute " + key + "mid=\"" + String.format(Locale.ROOT, "%.2f", mid) + "\" />" + type.group(2);
			body = body.substring(0, type.end()) + line + body.substring(type.end());
		}
		Files.write(file.toPath(), (xml.substring(0, start) + body + xml.substring(end)).getBytes(StandardCharsets.ISO_8859_1));
	}

	/** Shows the pointer position in the same percentages the XML uses. */
	private void showPosition(Point p) {
		int index = p.y / cellHeight() * columns() + p.x / cellWidth();
		if (p.x / cellWidth() >= columns() || index >= tiles.size()) {
			status.setText(" ");
			return;
		}
		Point2D inTile = new Point2D.Double((p.x % cellWidth()) / zoom, (p.y % cellHeight()) / zoom);
		status.setText(String.format("%s  %.1f,%.1f", tiles.get(index).getTileName(),
				inTile.getX() * 100 / TileComponent.TILE_WIDTH, inTile.getY() * 100 / TileComponent.TILE_HEIGHT));
	}

	private void refresh() {
		revalidate();
		repaint();
	}

	private void bind(String keys, Runnable action) {
		for (char key : keys.toCharArray()) {
			getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), keys);
		}
		getActionMap().put(keys, new AbstractAction() {
			public void actionPerformed(ActionEvent e) {
				action.run();
				refresh();
			}
		});
	}

	private void showWindow() {
		bind("eE", () -> enchanted = !enchanted);
		bind("pP", () -> showPaths = !showPaths);
		bind("dD", () -> dotted = !dotted);
		bind("rR", () -> {
			try {
				load();
				status.setText("Reloaded " + RealmLoader.DATA_PATH);
			}
			catch (RuntimeException ex) {
				ex.printStackTrace();
				status.setText("Reload failed: " + ex.getMessage());
			}
		});
		bind("+=", () -> zoom = Math.min(2.0, zoom * 1.25));
		bind("-_", () -> zoom = Math.max(0.3, zoom / 1.25));
		scroll = new JScrollPane(this);
		scroll.getVerticalScrollBar().setUnitIncrement(30);
		JFrame frame = new JFrame("Tile Path Gallery  -  E: enchanted   D: dots/lines   P: paths   R: reload   +/-: zoom"
				+ (EDITABLE ? "   drag a red dot to move the icon" : ""));
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.add(scroll, BorderLayout.CENTER);
		status.setFont(new Font("Dialog", Font.BOLD, 18));
		status.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
		frame.add(status, BorderLayout.NORTH);
		frame.setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds()); // fits the screen
		frame.setVisible(true);
	}

	private void writeImages(File folder) throws Exception {
		folder.mkdirs();
		for (boolean side : new boolean[] { false, true }) {
			enchanted = side;
			for (TileComponent tile : tiles) {
				BufferedImage image = new BufferedImage(TileComponent.TILE_WIDTH, TileComponent.TILE_HEIGHT, BufferedImage.TYPE_INT_RGB);
				Graphics2D g = image.createGraphics();
				paintTile(g, tile);
				g.dispose();
				ImageIO.write(image, "png", new File(folder, tile.getTileName().replace(' ', '_') + (side ? "_E" : "_N") + ".png"));
			}
		}
		System.out.println("Wrote " + tiles.size() * 2 + " images to " + folder);
	}

	public static void main(String[] args) throws Exception {
		if (args.length == 2 && "--png".equals(args[0])) {
			new TileGallery().writeImages(new File(args[1]));
			System.exit(0);
		}
		SwingUtilities.invokeLater(() -> new TileGallery().showWindow());
	}
}
