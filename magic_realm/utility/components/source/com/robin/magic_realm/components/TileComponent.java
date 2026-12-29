package com.robin.magic_realm.components;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.logging.Logger;

import javax.swing.ImageIcon;

import com.robin.game.objects.GameObject;
import com.robin.general.graphics.GraphicsUtil;
import com.robin.general.graphics.TextType;
import com.robin.general.graphics.TextType.Alignment;
import com.robin.general.io.ResourceFinder;
import com.robin.general.swing.IconFactory;
import com.robin.magic_realm.components.attribute.ColorMagic;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.utility.*;
import com.robin.magic_realm.components.wrapper.*;
import com.robin.magic_realm.map.Tile;

public class TileComponent extends ChitComponent {
	private static String DEFAULT_IMAGE_PATH = "default";
	private static boolean emergencyUpdateCalled = false; // only attempt this once!!
	private static boolean showBorderlandConnectedClearings = false; // for debugging!
	
	public static final int DISPLAY_TILES_STYLE_CLASSIC = 0;
	public static final int DISPLAY_TILES_STYLE_LEGENDARY = 1;
	public static final int DISPLAY_TILES_STYLE_LEGENDARY_WITH_ICONS = 2;
	public static int displayTilesStyle = DISPLAY_TILES_STYLE_CLASSIC;

	private static Logger logger = Logger.getLogger(TileComponent.class.getName());
	
	private static final int CHIT_PLACEMENT_OFFSET = 3;
	// public static final int TILE_EDGE_LENGTH = 187; // This is based on my image set of images 374x324 (http://www.thewinternet.com/magicrealm/)
	public static final double TILE_EDGE_LENGTH = 248; // This is based on my image set of images 497x431 (enlarged by 133%)

	protected static final double root3 = Math.sqrt(3);
	public static final int TILE_WIDTH = (int) (TILE_EDGE_LENGTH * 2.0);
	public static final int TILE_HEIGHT = (int) (TILE_EDGE_LENGTH * root3);
	public static final int CLEARING_RADIUS = (int) (TILE_EDGE_LENGTH / 6.0);
	public static final int EDGE_RADIUS = (int) (TILE_EDGE_LENGTH / 8.0);
	
	public static Dimension iconDimensions = null;

	protected static final int DRAW_BORDER = 5;

	public static final String NORMAL = LIGHT_SIDE_UP;
	public static final String ENCHANTED = DARK_SIDE_UP;

	public static final int NORMAL_INDEX = 0;
	public static final int ENCHANTED_INDEX = 1;

	protected static final double radians_degrees60 = (Math.PI * 60.0) / 180.0;
	public static final float[] dash_style = { 7.0f, 3.0f };

	/** Cache: clearing-pair key → path geometry, computed lazily on first use. */
	public static final java.util.Map<String, ClearingPath> clearingPathCache = new java.util.HashMap<>();

	/** Set true to enable [PATH-DBG] diagnostic logging for the clearing path cache. */
	public static boolean PATH_DEBUG = true;

	/** Clears the entire path cache. Call when tile positions change (e.g. map reset). */
	public static void clearPathCache() {
		if (PATH_DEBUG) System.err.println("[PATH-DBG] clearPathCache() — cache wiped (" + clearingPathCache.size() + " entries)");
		clearingPathCache.clear();
	}

	/** Single-clearing key fragment: tileName_sideIndex_numString. */
	public static String clearingKey(ClearingDetail c) {
		return c.getParent().getTileName() + "_" + c.getSide() + "_" + c.getNumString();
	}

	/** Order-independent cache key for a clearing pair. */
	public static String clearingPairKey(ClearingDetail c1, ClearingDetail c2) {
		String k1 = clearingKey(c1);
		String k2 = clearingKey(c2);
		return k1.compareTo(k2) <= 0 ? k1 + "-" + k2 : k2 + "-" + k1;
	}

	/** Cached geometry for the arc between two clearings. */
	public static class ClearingPath {
		public final Point mid;         // arc midpoint in absolute map coordinates
		public final Point posC1;       // absolute position of the "first" clearing (smaller key)
		public final Point ctrlMidToC1; // QuadBezier control from mid toward c1; null = straight
		public final Point posC2;       // absolute position of the "second" clearing (larger key)
		public final Point ctrlMidToC2; // QuadBezier control from mid toward c2; null = straight
		// Cross-tile two-segment support: the half-arc toward one clearing crosses the tile boundary
		// and must be drawn as two Bezier segments (mid→edge, edge→clearing) for visual accuracy.
		public final Point edgePoint;      // tile boundary point; null for same-tile paths
		public final Point ctrlMidToEdge;  // ctrl for mid→edgePoint; null = straight
		public final Point ctrlEdgeToFar;  // ctrl for edgePoint→far clearing; null = straight
		public final boolean farIsC2;      // which endpoint needs the two-segment treatment

		public ClearingPath(Point mid, Point posC1, Point ctrlMidToC1, Point posC2, Point ctrlMidToC2) {
			this(mid, posC1, ctrlMidToC1, posC2, ctrlMidToC2, null, null, null, false);
		}
		public ClearingPath(Point mid, Point posC1, Point ctrlMidToC1, Point posC2, Point ctrlMidToC2,
		                    Point edgePoint, Point ctrlMidToEdge, Point ctrlEdgeToFar, boolean farIsC2) {
			this.mid = mid;
			this.posC1 = posC1; this.ctrlMidToC1 = ctrlMidToC1;
			this.posC2 = posC2; this.ctrlMidToC2 = ctrlMidToC2;
			this.edgePoint = edgePoint;
			this.ctrlMidToEdge = ctrlMidToEdge;
			this.ctrlEdgeToFar = ctrlEdgeToFar;
			this.farIsC2 = farIsC2;
		}
	}

	/**
	 * Normalizes a clearing to its game-state face (isLightSideUp only, ignoring showFlipside).
	 * showFlipside is a view-only toggle (user holds Shift to peek at the other side) and must
	 * not affect character placement cache keys — the character hasn't moved.
	 */
	private static ClearingDetail gameStateClearing(ClearingDetail c) {
		TileComponent tile = c.getParent();
		int gameFace = tile.isLightSideUp() ? NORMAL_INDEX : ENCHANTED_INDEX;
		if (c.getSide() == gameFace) return c;
		for (ClearingDetail cd : tile.clearings[gameFace]) {
			if (cd.getNumString().equals(c.getNumString())) return cd;
		}
		return c;
	}

	/**
	 * Returns cached arc geometry for the given clearing pair, computing it on first use.
	 * Returns null if tiles are not yet positioned (defer and retry on next repaint).
	 */
	public static ClearingPath getClearingPath(ClearingDetail c1, ClearingDetail c2) {
		// Normalize to game-state face before keying/computing — ignores showFlipside view toggle.
		c1 = gameStateClearing(c1);
		c2 = gameStateClearing(c2);
		String key = clearingPairKey(c1, c2);
		ClearingPath cp = clearingPathCache.get(key);
		if (cp != null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] getClearingPath HIT  key=" + key + " mid=" + cp.mid);
			return cp;
		}
		if (PATH_DEBUG) System.err.println("[PATH-DBG] getClearingPath MISS key=" + key
			+ " c1=" + clearingKey(c1) + "(side=" + c1.getSide() + ",facing=" + c1.getParent().getFacingIndex() + ",lightUp=" + c1.getParent().isLightSideUp() + ",flipside=" + c1.getParent().showFlipside + ")"
			+ " c2=" + clearingKey(c2) + "(side=" + c2.getSide() + ",facing=" + c2.getParent().getFacingIndex() + ",lightUp=" + c2.getParent().isLightSideUp() + ",flipside=" + c2.getParent().showFlipside + ")"
			+ " sameTile=" + (c1.getParent() == c2.getParent()));
		cp = c1.getParent() == c2.getParent() ? cpSameTile(c1, c2) : cpCrossTile(c1, c2);
		if (cp != null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] getClearingPath COMPUTED key=" + key + " mid=" + cp.mid
				+ " posC1=" + cp.posC1 + " posC2=" + cp.posC2
				+ " ctrlToC1=" + cp.ctrlMidToC1 + " ctrlToC2=" + cp.ctrlMidToC2);
			clearingPathCache.put(key, cp);
		} else {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] getClearingPath NULL  key=" + key + " — will fall back to straight-line midpoint");
		}
		return cp;
	}

	private static ClearingPath cpSameTile(ClearingDetail c1, ClearingDetail c2) {
		TileComponent tile = c1.getParent();
		java.awt.Rectangle loc = tile.getLastPaintLocation();
		if (loc == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpSameTile NULL: tile.getLastPaintLocation()==null tile=" + tile.getTileName());
			return null;
		}
		Point abs1 = cpAbsPos(c1, tile);
		Point abs2 = cpAbsPos(c2, tile);
		if (abs1 == null || abs2 == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpSameTile NULL: abs pos null — abs1=" + abs1 + " abs2=" + abs2 + " c1=" + clearingKey(c1) + " c2=" + clearingKey(c2));
			return null;
		}
		PathDetail path = c1.getConnectingPath(c2);
		if (path == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpSameTile NULL: getConnectingPath returned null — c1=" + clearingKey(c1) + " c2=" + clearingKey(c2));
			return null;
		}
		boolean c1First = clearingKey(c1).compareTo(clearingKey(c2)) <= 0;
		Point mid, ctrl1, ctrl2;
		if (path.getArcPoint() != null) {
			Point rot = tile.convertPoint(path.getArcPoint());
			Point arc = new Point(loc.x + rot.x, loc.y + rot.y);
			mid   = new Point((abs1.x + 2*arc.x + abs2.x)/4, (abs1.y + 2*arc.y + abs2.y)/4);
			ctrl1 = new Point((abs1.x + arc.x)/2, (abs1.y + arc.y)/2);
			ctrl2 = new Point((arc.x + abs2.x)/2, (arc.y + abs2.y)/2);
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpSameTile OK curved: c1=" + clearingKey(c1) + " c2=" + clearingKey(c2) + " arc=" + arc + " mid=" + mid);
		} else {
			mid = new Point((abs1.x + abs2.x)/2, (abs1.y + abs2.y)/2);
			ctrl1 = null; ctrl2 = null;
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpSameTile OK straight (no arc point): c1=" + clearingKey(c1) + " c2=" + clearingKey(c2) + " mid=" + mid);
		}
		return new ClearingPath(mid,
			c1First ? abs1 : abs2, c1First ? ctrl1 : ctrl2,
			c1First ? abs2 : abs1, c1First ? ctrl2 : ctrl1);
	}

	private static ClearingPath cpCrossTile(ClearingDetail c1, ClearingDetail c2) {
		TileComponent tile1 = c1.getParent();
		TileComponent tile2 = c2.getParent();
		if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile: c1=" + clearingKey(c1) + " tile1=" + tile1.getTileName() + " c2=" + clearingKey(c2) + " tile2=" + tile2.getTileName());
		PathDetail pathOut = cpFindEdgePathToTile(c1, tile2);
		PathDetail pathIn  = cpFindEdgePathToTile(c2, tile1);
		if (pathOut == null || pathIn == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile NULL: pathOut=" + pathOut + " pathIn=" + pathIn + " — no edge path found");
			return null;
		}
		if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile: pathOut=" + pathOut.getType() + " edge=" + pathOut.getEdge() + " pathIn=" + pathIn.getType() + " edge=" + pathIn.getEdge());
		ClearingDetail edgeOut = pathOut.getEdgeAsClearing();
		ClearingDetail edgeIn  = pathIn.getEdgeAsClearing();
		if (edgeOut == null || edgeIn == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile NULL: edgeOut=" + edgeOut + " edgeIn=" + edgeIn + " — getEdgeAsClearing returned null");
			return null;
		}
		Point abs1       = cpAbsPos(c1,      tile1);
		Point abs2       = cpAbsPos(c2,      tile2);
		Point absEdgeOut = cpAbsPos(edgeOut, tile1);
		Point absEdgeIn  = cpAbsPos(edgeIn,  tile2);
		if (abs1 == null || abs2 == null || absEdgeOut == null || absEdgeIn == null) {
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile NULL: abs pos null — abs1=" + abs1 + " abs2=" + abs2 + " absEdgeOut=" + absEdgeOut + " absEdgeIn=" + absEdgeIn);
			return null;
		}
		Point arcOut = cpArcAbs(pathOut, tile1);
		Point arcIn  = cpArcAbs(pathIn,  tile2);
		double len1  = cpBezierLen(abs1, arcOut, absEdgeOut);
		double len2  = cpBezierLen(absEdgeIn, arcIn, abs2);
		double total = len1 + len2;
		if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile geometry: abs1=" + abs1 + " absEdgeOut=" + absEdgeOut + " arcOut=" + arcOut + " absEdgeIn=" + absEdgeIn + " arcIn=" + arcIn + " abs2=" + abs2 + " len1=" + String.format("%.1f", len1) + " len2=" + String.format("%.1f", len2));
		boolean c1First = clearingKey(c1).compareTo(clearingKey(c2)) <= 0;
		Point mid, ctrl1, ctrl2, edgePt, ctrlMidToEdge, ctrlEdgeToFar;
		boolean farIsC2;
		// Average the two edge positions (they should be ~1px apart across the tile boundary)
		Point edgeMid = new Point((absEdgeOut.x + absEdgeIn.x) / 2, (absEdgeOut.y + absEdgeIn.y) / 2);
		if (total > 0) {
			double half = total / 2.0;
			if (half <= len1) {
				// Mid is on pathOut (between c1 and tile edge); two-segment direction is toward c2
				double t = half / len1;
				mid   = cpBezierAt(abs1, arcOut, absEdgeOut, t);
				ctrl1 = cpSubCtrlLeft(abs1, arcOut, t);       // mid → c1 (single seg, correct)
				ctrl2 = arcIn;                                 // kept for single-seg fallback
				edgePt         = edgeMid;
				ctrlMidToEdge  = cpSubCtrlRight(arcOut, absEdgeOut, t); // right-half-pathOut ctrl
				ctrlEdgeToFar  = arcIn;                                  // full pathIn ctrl
				farIsC2 = c1First;
				if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile mid on pathOut segment t=" + String.format("%.3f",t) + " mid=" + mid + " ctrl1=" + ctrl1 + " ctrl2=" + ctrl2 + " ctrlMidToEdge=" + ctrlMidToEdge + " ctrlEdgeToFar=" + ctrlEdgeToFar + " farIsC2=" + farIsC2);
			} else {
				// Mid is on pathIn (between tile edge and c2); two-segment direction is toward c1
				double t = (half - len1) / len2;
				mid   = cpBezierAt(absEdgeIn, arcIn, abs2, t);
				ctrl2 = cpSubCtrlRight(arcIn, abs2, t);       // mid → c2 (single seg, correct)
				ctrl1 = cpSubCtrlLeft(absEdgeIn, arcIn, t);   // kept for single-seg fallback
				edgePt         = edgeMid;
				ctrlMidToEdge  = cpSubCtrlLeft(absEdgeIn, arcIn, t); // left-half-pathIn ctrl (reversed = same)
				ctrlEdgeToFar  = arcOut;                              // full pathOut ctrl (reversed)
				farIsC2 = !c1First;
				if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile mid on pathIn segment t=" + String.format("%.3f",t) + " mid=" + mid + " ctrl1=" + ctrl1 + " ctrl2=" + ctrl2 + " ctrlMidToEdge=" + ctrlMidToEdge + " ctrlEdgeToFar=" + ctrlEdgeToFar + " farIsC2=" + farIsC2);
			}
		} else {
			mid = edgeMid;
			ctrl1 = arcOut; ctrl2 = arcIn;
			edgePt = null; ctrlMidToEdge = null; ctrlEdgeToFar = null; farIsC2 = false;
			if (PATH_DEBUG) System.err.println("[PATH-DBG] cpCrossTile total=0 fallback: mid=" + mid);
		}
		return new ClearingPath(mid,
			c1First ? abs1 : abs2, c1First ? ctrl1 : ctrl2,
			c1First ? abs2 : abs1, c1First ? ctrl2 : ctrl1,
			edgePt, ctrlMidToEdge, ctrlEdgeToFar, farIsC2);
	}

	private static PathDetail cpFindEdgePathToTile(ClearingDetail clearing, TileComponent targetTile) {
		TileComponent tile = clearing.getParent();
		// Iterate tile.paths directly and use hasClearing() — getConnectedPaths() calls
		// findConnection() which has a c2 bug that silently drops cross-tile edge paths when
		// the interior clearing is stored as c2 in PathDetail.
		// Also get the same clearing on the other face (hasClearing uses reference equality).
		ClearingDetail altClearing = tile.getClearing(clearing.getNumString());
		if (PATH_DEBUG) System.err.println("[PATH-DBG]   cpFindEdgePathToTile: clearing=" + clearingKey(clearing) + " targetTile=" + targetTile.getTileName() + " tileRot=" + tile.getRotation() + " searchingBothFaces");
		for (int face = 0; face < tile.paths.length; face++) {
			for (PathDetail path : tile.paths[face]) {
				if (!path.connectsToAnEdge()) continue;
				if (!path.hasClearing(clearing) && (altClearing == null || !path.hasClearing(altClearing))) continue;
				String rawEdge = path.getEdge();
				if (rawEdge == null) continue;
				String rotEdge = com.robin.magic_realm.map.Tile.convertEdge(rawEdge, tile.getRotation());
				TileComponent adj = tile.getAdjacentTile(rotEdge);
				if (PATH_DEBUG) System.err.println("[PATH-DBG]   cpFindEdgePathToTile: face=" + face + " path=" + path.getType() + " rawEdge=" + rawEdge + " rotEdge=" + rotEdge + " adj=" + (adj==null?"null":adj.getTileName()) + " match=" + (adj==targetTile));
				if (adj == targetTile) return path;
			}
		}
		if (PATH_DEBUG) System.err.println("[PATH-DBG]   cpFindEdgePathToTile: NO path found from " + clearingKey(clearing) + " to tile " + targetTile.getTileName());
		return null;
	}

	private static Point cpAbsPos(ClearingDetail clearing, TileComponent tile) {
		Point abs = clearing.getAbsolutePosition();
		if (abs != null) return abs;
		java.awt.Rectangle loc = tile.getLastPaintLocation();
		if (loc == null) return null;
		Point pos = clearing.getPosition();
		if (pos == null) return null;
		Point rot = tile.convertPoint(pos);
		return new Point(loc.x + rot.x, loc.y + rot.y);
	}

	private static Point cpArcAbs(PathDetail path, TileComponent tile) {
		if (path.getArcPoint() == null) return null;
		java.awt.Rectangle loc = tile.getLastPaintLocation();
		if (loc == null) return null;
		Point rot = tile.convertPoint(path.getArcPoint());
		return new Point(loc.x + rot.x, loc.y + rot.y);
	}

	private static double cpBezierLen(Point p1, Point ctrl, Point p2) {
		if (p1 == null || p2 == null) return 0;
		if (ctrl == null) return p1.distance(p2);
		return (p1.distance(ctrl) + ctrl.distance(p2) + p1.distance(p2)) / 2.0;
	}

	private static Point cpBezierAt(Point p1, Point ctrl, Point p2, double t) {
		double u = 1 - t;
		if (ctrl == null) return new Point((int)(p1.x + t*(p2.x-p1.x)), (int)(p1.y + t*(p2.y-p1.y)));
		return new Point((int)(u*u*p1.x + 2*u*t*ctrl.x + t*t*p2.x), (int)(u*u*p1.y + 2*u*t*ctrl.y + t*t*p2.y));
	}

	private static Point cpSubCtrlLeft(Point p1, Point ctrl, double t) {
		if (ctrl == null) return null;
		return new Point((int)(p1.x + t*(ctrl.x-p1.x)), (int)(p1.y + t*(ctrl.y-p1.y)));
	}

	private static Point cpSubCtrlRight(Point ctrl, Point p2, double t) {
		if (ctrl == null) return null;
		return new Point((int)(ctrl.x + t*(p2.x-ctrl.x)), (int)(ctrl.y + t*(p2.y-ctrl.y)));
	}

	private static Color DEFAULT_MARK_COLOR = Color.green;

	protected boolean marked = false;
	protected Color markColor = DEFAULT_MARK_COLOR;
	
	protected GameWrapper game;
	protected RealmCalendar calendar;

	// protected double TILE_EDGE_LENGTH;
	// protected int TILE_WIDTH;
	// protected int TILE_HEIGHT;
	// protected int CLEARING_RADIUS;

	protected HashMap<String,String>[] tileImagePath;
//	protected String[] tileFolderName;
//	protected String[] tileImageName;
	protected ArrayList<ClearingDetail>[] clearings;
	protected ArrayList<PathDetail>[] paths;
	protected Point[] offroadPos;

	// if 0, then image is solid and drawing is not seen
	// if 100, then image is not seen, and drawing is solid
	protected int imageTransparency = 0; // default is solid image only

	protected int rotation;

	private long lastPaintedVersion = 0;
	private boolean alwaysPaint = false;
	private boolean needsRepaint = true;

	private Hashtable<String,TileComponent> edgeTiles = new Hashtable<>();
	private boolean adjacencyInitAttempted = false;

	private Rectangle lastPaintLocation = null;
	private Point[] lastOffroadPaintLocation = new Point[2];

	private boolean showFlipside = false;

	// Local variables (no need to store these in GameObject - or at least not yet)

	protected TileComponent() {
		super(null);
		// Empty constructor for EmptyTileComponent
	}

	public TileComponent(GameObject obj) {
		super(obj);
		game = GameWrapper.findGame(obj.getGameData());
		calendar = RealmCalendar.getCalendar(obj.getGameData());
		initSize();
		lightColor = Color.darkGray;
		darkColor = Color.darkGray;
	}

	public String getLightSideStat() {
		return "normal";
	}

	public String getDarkSideStat() {
		return "enchanted";
	}

	public void setShowFlipside(boolean val) {
		showFlipside = val;
		needsRepaint = true;
	}

	/**
	 * Returns a collection of strings representing precise connected edges AFTER rotation (ie., N,S,NE)
	 */
	public ArrayList<String> getConnectedEdges() {
		ArrayList<String> list = new ArrayList<>();
		for (PathDetail path : paths[getFacingIndex()]) {
			String edge = path.getEdge();
			if (edge != null) {
				String rotEdge = Tile.convertEdge(edge, rotation);
				list.add(rotEdge);
			}
		}

		return list;
	}

	public PathDetail getEdgePath(String edgeName) {
		for (PathDetail path : paths[getFacingIndex()]) {
			String edge = path.getEdge();
			if (edge != null) {
				String rotEdge = Tile.convertEdge(edge, rotation);
				if (rotEdge.equals(edgeName)) {
					return path;
				}
			}
		}
		return null;
	}

	/**
	 * Returns a collection of PathDetail objects that connect this clearing to another (or null if none)
	 */
	public ArrayList<PathDetail> findConnections(ClearingDetail clearing) {
		ArrayList<PathDetail> connections = new ArrayList<>();
		for (PathDetail path : paths[getFacingIndex()]) {
			if (path.findConnection(clearing) != null) {
				connections.add(path);
			}
		}
		return connections.isEmpty() ? null : connections;
	}
	
	public ArrayList<PathDetail> findConnectedMapEdges(ClearingDetail clearing) {
		ArrayList<PathDetail> connections = new ArrayList<>();
		for (PathDetail path : paths[getFacingIndex()]) {
			if (path.connectsToMapEdge() && path.hasClearing(clearing)) {
				connections.add(path);
			}
		}
		return connections.isEmpty() ? null : connections;
	}
	
	/**
	 * Returns all clearings on this side
	 */
	public ArrayList getShowingClearings() {
		return new ArrayList(clearings[getFacingIndex()]);
	}

	public boolean isEnchanted() {
		return getFacingIndex()==ENCHANTED_INDEX;
	}

	public int getFacingIndex() {
		int facingIndex = isLightSideUp() ? NORMAL_INDEX : ENCHANTED_INDEX;
		if (showFlipside) {
			facingIndex = facingIndex == NORMAL_INDEX ? ENCHANTED_INDEX : NORMAL_INDEX;
		}
		return facingIndex;
	}

	public String getFacingName() {
		return getFacingIndex() == NORMAL_INDEX ? "green" : "enchanted";
	}

	public String getName() {
		return TILE;
	}

	public void setRotation(int val) {
		if (val != rotation) clearPathCache();
		rotation = val;
	}

	public void initSize() {
		Dimension size = new Dimension(TILE_WIDTH + 4, TILE_HEIGHT + 4);
		setMinimumSize(size);
		setMaximumSize(size);
		setPreferredSize(size);
		initDetail();
	}

	public int getChitSize() {
		return TILE_WIDTH;
	}

	protected void initDetail() {
//		tileFolderName = new String[2];
//		tileImageName = new String[2];
		tileImagePath = new HashMap[2];
		clearings = new ArrayList[2];
		paths = new ArrayList[2];
		offroadPos = new Point[2];
		initSide(NORMAL_INDEX, gameObject.getAttributeBlock("normal"));
		initSide(ENCHANTED_INDEX, gameObject.getAttributeBlock("enchanted"));
	}

	public String getTileNameNoBoard() {
		String name = gameObject.getName();
		String bn = getGameObject().getThisAttribute(Constants.BOARD_NUMBER);
		if (bn!=null) {
			name = name.substring(0,name.length()-bn.length()-1);
		}
		return name;
	}
	public String getTileName() {
		return gameObject.getName();
	}

	public String getTileCode() {
		String code = gameObject.getThisAttribute("code");
		if (gameObject.hasThisAttribute(Constants.BOARD_NUMBER)) {
			return code + "[" + gameObject.getThisAttribute(Constants.BOARD_NUMBER) + "]";
		}
		return code;
	}

	public String getTileType() {
		return gameObject.getThisAttribute(RealmComponent.TILE_TYPE);
	}

	public static Hashtable<String, Point> getEdgePositionHash() {
		Hashtable<String, Point> edgePositionHash = new Hashtable<>();
		edgePositionHash.put("S", new Point(TILE_WIDTH >> 1, TILE_HEIGHT));
		edgePositionHash.put("SW", new Point(TILE_WIDTH >> 3, TILE_HEIGHT - (TILE_HEIGHT >> 2)));
		edgePositionHash.put("NW", new Point(TILE_WIDTH >> 3, TILE_HEIGHT >> 2));
		edgePositionHash.put("N", new Point(TILE_WIDTH >> 1, 0));
		edgePositionHash.put("NE", new Point(TILE_WIDTH - (TILE_WIDTH >> 3), TILE_HEIGHT >> 2));
		edgePositionHash.put("SE", new Point(TILE_WIDTH - (TILE_WIDTH >> 3), TILE_HEIGHT - (TILE_HEIGHT >> 2)));
		return edgePositionHash;
	}
	private static String[] EDGE_ORDER = {"S","SW","NW","N","NE","SE"};
	public String translateEdgeBasedOnRotation(String edge) {
		int rot = getRotation();
		for (int i=0;i<EDGE_ORDER.length;i++) {
			if (EDGE_ORDER[i].equals(edge)) {
				return EDGE_ORDER[(i+rot)%6];
			}
		}
		return edge;
	}

	public void initFilepaths() {
		initFilepath(NORMAL_INDEX);
		initFilepath(ENCHANTED_INDEX);
	}
	
	protected void initFilepath(int side) {
		String folder = gameObject.getThisAttribute("folder");
		String imageName = gameObject.getThisAttribute("image");
		String imageEnd = side == NORMAL_INDEX ? "1" : "-e1";
		String ext = ".gif";
		String folderPath = "images/"+folder;
		String fullImage = imageName + imageEnd + ext;
		tileImagePath[side] = new HashMap<>();
		if (displayTilesStyle == DISPLAY_TILES_STYLE_LEGENDARY) {
			String legendaryTilePath = folderPath+"_legendary"+"/"+fullImage;
			if (ResourceFinder.exists(legendaryTilePath)) {
				folderPath=folderPath+"_legendary";
			}
		}
		else if (displayTilesStyle == DISPLAY_TILES_STYLE_LEGENDARY_WITH_ICONS) {
			String legendaryWithIconsTilePath = folderPath+"_legendary_icons"+"/"+fullImage;
			if (ResourceFinder.exists(legendaryWithIconsTilePath)) {
				folderPath=folderPath+"_legendary_icons";
			}
		}
		folderPath=folderPath+"/";
		if (calendar!=null) {
			for (GameObject season:calendar.getAllSeasons()) {
				String seasonName = season.getName();
				String seasonTilePath = folderPath+seasonName.toLowerCase()+"/"+fullImage;
				if (ResourceFinder.exists(seasonTilePath)) {
					tileImagePath[side].put(seasonName,seasonTilePath);
				}
			}
		}
		tileImagePath[side].put(DEFAULT_IMAGE_PATH,folderPath+fullImage);
	}
	
	protected void initSide(int side, Hashtable hash) {
		String tileSideName = side == NORMAL_INDEX ? "green" : "enchanted";
		initFilepath(side);
				
		// Setup clearings
		Hashtable clearingPositionHash = new Hashtable();
		clearings[side] = new ArrayList<>();
		for (int i = 1; i <= 6; i++) {
			String typeKey = "clearing_" + i + "_type";
			String xyKey = "clearing_" + i + "_xy";
			String magicKey = "clearing_" + i + "_magic";
			String extraKey = "clearing_" + i + "_extra";
			String type = (String) hash.get(typeKey);
			if (type != null) {
				String pos = (String) hash.get(xyKey);
				ClearingDetail detail = new ClearingDetail(this, i, type, readPoint(pos), side);
				
				// Read magic
				String magic = (String) hash.get(magicKey);
				if (magic != null && magic.length() > 0) {
					for (int m = ClearingDetail.MAGIC_WHITE; m <= ClearingDetail.MAGIC_VARIED; m++) {
						if (magic.indexOf(ClearingDetail.MAGIC_CHAR[m]) >= 0) {
							detail.setMagic(m, true);
							darkColor = detail.getColor();
						}
					}
				}
				
				// Read extras (if any)
				String extras = (String) hash.get(extraKey);
				if (extras!=null && extras.length()>0) {
					StringTokenizer tokens = new StringTokenizer(extras,",");
					while(tokens.hasMoreTokens()) {
						detail.addExtra(tokens.nextToken());
					}
				}
				
				// Add it
				clearings[side].add(detail);
				clearingPositionHash.put(detail.getName(), detail);
			}
		}
		// Setup paths
		Hashtable edgePositionHash = getEdgePositionHash();
		paths[side] = new ArrayList<>();
		int i = 1;
		String from;
		while ((from = (String) hash.get("path_" + i + "_from")) != null) {
			String to = (String) hash.get("path_" + i + "_to");
			String type = (String) hash.get("path_" + i + "_type");
			String arcPoint = (String) hash.get("path_" + i + "_arc"); // optional

			ClearingDetail fromC = (ClearingDetail) clearingPositionHash.get(from);
			ClearingDetail toC = (ClearingDetail) clearingPositionHash.get(to);
			Point arc = readPoint(arcPoint);
			PathDetail pathDetail;
			if (fromC != null && toC != null) {
				pathDetail = new PathDetail(this, i, from, to, fromC, toC, arc, type, tileSideName);
			}
			else {
				// connects to edge
				ClearingDetail c1 = fromC == null ? new ClearingDetail(this, from, (Point) edgePositionHash.get(from), side) : fromC;
				ClearingDetail c2 = toC == null ? new ClearingDetail(this, to, (Point) edgePositionHash.get(to), side) : toC;
				pathDetail = new PathDetail(this, i, from, to, c1, c2, arc, type, tileSideName);
			}
			paths[side].add(pathDetail);
			i++;
		}

		// Setup offroad
		String offroad = (String) hash.get("offroad_xy");
		if (offroad != null) {
			offroadPos[side] = readPoint(offroad);
		}
		else {
			offroadPos[side] = new Point(0, 0);
		}
	}

	/**
	 * Reads the x,y version of the point from the String, and returns a Point that has been adjusted for tile size
	 */
	protected Point readPoint(String pos) {
		if (pos != null) {
			StringTokenizer st = new StringTokenizer(pos, ",");
			float px = Float.valueOf(st.nextToken()).floatValue();
			float py = Float.valueOf(st.nextToken()).floatValue();
			int x = (int) ((px * TILE_WIDTH) / 100.0);
			int y = (int) ((py * TILE_HEIGHT) / 100.0);
			return new Point(x, y);
		}
		return null;
	}

	// public Dimension getTileSize() {
	// return new Dimension(TILE_WIDTH,TILE_HEIGHT);
	// }
	public Shape getShape(int x, int y, int size) {
		return getHexShape(x, y, TILE_WIDTH, TILE_HEIGHT, size);
	}
	protected String getExtraBoardShadingType() {
		return null; // Never use an extra shading type for tiles - they already have a letter
	}

	public static Shape getHexShape(int x, int y, int tw, int th, int size) {
		int border = (tw - size) >> 1;
		Polygon hexBorder = new Polygon();
		int w = tw - (border << 1);
		int h = th - (border << 1);

		int xmod = w >> 2;
		int ymod = h >> 1;
		hexBorder.addPoint(x, y + ymod);
		hexBorder.addPoint(x + xmod, y);
		hexBorder.addPoint(x + w - xmod, y);
		hexBorder.addPoint(x + w, y + ymod);
		hexBorder.addPoint(x + w - xmod, y + h);
		hexBorder.addPoint(x + xmod, y + h);
		return hexBorder;
	}

	public static Shape getHexShape(int x, int y, int sx, int sy, int insetBorder, double scale) {
		double dx = (x * scale) + sx;
		double dy = (y * scale) + sy;
		double val = TILE_EDGE_LENGTH * scale;
		double dib = insetBorder * scale;
		int tw = (int) (val * 2.0);
		int th = (int) (val * root3);
		return getHexShape((int) dx, (int) dy, tw, th, tw - (int) (dib * 2));
	}

	/**
	 * A method to do the rotate calculations
	 */
	public Point convertPoint(Point unrotatedPoint) {
		Point2D.Double tileCenter = new Point2D.Double(TILE_WIDTH >> 1, TILE_HEIGHT >> 1);
		Point2D rotatedPoint = GraphicsUtil.rotate(unrotatedPoint, tileCenter, rotation * radians_degrees60);
		return new Point((int) rotatedPoint.getX(), (int) rotatedPoint.getY());
	}

	public ClearingDetail findClearing(Point relativePoint) {
		Point2D.Double tileCenter = new Point2D.Double(TILE_WIDTH >> 1, TILE_HEIGHT >> 1);
		Point2D rotatedPoint = GraphicsUtil.rotate(relativePoint, tileCenter, -rotation * radians_degrees60);
		int tx = (int) rotatedPoint.getX();
		int ty = (int) rotatedPoint.getY();
		for (ClearingDetail clearing : clearings[getFacingIndex()]) {
			Point p = clearing.getPosition();
			Shape s = getClearingShape(p, CLEARING_RADIUS);
			if (s.contains(tx, ty)) {
				return clearing;
			}
		}
		// Check map edges (if any)
		for (ClearingDetail clearing : getMapEdges()) {
			Point p = clearing.getPosition();
			Shape s = getClearingShape(p, EDGE_RADIUS);
			if (s.contains(tx, ty)) {
				return clearing;
			}
		}
		return null;
	}

	public ArrayList<ClearingDetail> getClearings() {
		return getClearings(null);
	}

	public int getClearingCount() {
		return getClearings().size();
	}

	/**
	 * @param clearingType If clearingType is null, all clearings are returned
	 */
	public ArrayList<ClearingDetail> getClearings(String clearingType) {
		ArrayList<ClearingDetail> list = new ArrayList<>();
		for (ClearingDetail clearing : clearings[getFacingIndex()]) {
			if (clearingType == null || clearing.getType().equals(clearingType)) {
				list.add(clearing);
			}
		}
		return list;
	}
	public ArrayList<ClearingDetail> getEnchantedClearings() {
		ArrayList<ClearingDetail> list = new ArrayList<>();
		for (ClearingDetail clearing : clearings[ENCHANTED_INDEX]) {
			list.add(clearing);
		}
		return list;
	}
	
	public ClearingDetail getClearing(String numString) {
		try {
			int clearingNum = Integer.parseInt(numString);
			return getClearing(clearingNum);
		}
		catch(NumberFormatException ex) {
			// Not a number, try edge
			String edge = numString.substring(1); // skip dot
			for (ClearingDetail mapEdge:getMapEdges()) {
				if (mapEdge.getType().equals(edge)) {
					return mapEdge;
				}
			}
		}
		return null;
	}

	public ClearingDetail getClearing(int clearingNum) {
		for (ClearingDetail clearing : clearings[getFacingIndex()]) {
			if (clearing.getNum() == clearingNum) {
				return clearing;
			}
		}
		return null;
	}
	
	public ArrayList<ClearingDetail> getMapEdges() {
		ArrayList<ClearingDetail> mapEdges = new ArrayList<>();
		for (PathDetail path : paths[getFacingIndex()]) {
			if (path.connectsToMapEdge()) {
				mapEdges.add(path.getEdgeAsClearing());
			}
		}
		return mapEdges; // Could be empty if the tile is only connected to other tiles
	}
	
	/**
	 * Call when the overall map has changed, like when building the map.
	 */
	public void resetClearingPositions() {
		int facingIndex = getFacingIndex();
		ArrayList<ClearingDetail> allClearings = new ArrayList<>();

		// Regular clearings
		allClearings.addAll(clearings[facingIndex]);

		// Edge of the map clearings
		allClearings.addAll(getMapEdges()); // Might not be any

		for (ClearingDetail detail : allClearings) {
			detail.setAbsolutePosition(null);
		}
	}

	private void forceClearingPositionUpdate(boolean debug) {
		// Update absolute clearing locations (used when determining halfway points)
		int facingIndex = getFacingIndex();
		
		ArrayList<ClearingDetail> allClearings = new ArrayList<>();
		// Regular clearings
		allClearings.addAll(clearings[facingIndex]);
		
		// Edge of the map clearings
		allClearings.addAll(getMapEdges()); // Might not be any
		
		for (ClearingDetail detail : allClearings) {
			if (detail.getAbsolutePosition() == null) {
				Point rotatedPosition = convertPoint(detail.getPosition());
				Point absPos = new Point(lastPaintLocation.x + rotatedPosition.x, lastPaintLocation.y + rotatedPosition.y);
				detail.setAbsolutePosition(absPos);
//				if (!lastPaintLocation.contains(absPos)) { // This can happen with edge clearings now, so remove this error
//					System.err.println("Problem setting absolute position in TileComponent:");
//					System.err.println(" lastPaintLocation = " + lastPaintLocation);
//					System.err.println("   rotatedPosition = " + rotatedPosition);
//					System.err.println("            absPos = " + absPos);
//				}
			}
		}
	}

	public void paintTo(Graphics g, int x, int y, int w, int h) {
		lastPaintLocation = new Rectangle(x, y, w, h);
		forceClearingPositionUpdate(false);
		paint(g.create(x, y, w, h));
	}

	public void paintComponent(Graphics g1) {
		logger.finer(getTileName() + "  lastPaintedVersion=" + lastPaintedVersion + "   thisVersion=" + gameObject.getVersion());
		if (alwaysPaint || needsRepaint || lastPaintedVersion != gameObject.getVersion()) {
			logger.finer(getTileName() + "  Painting!!");
			needsRepaint = false;
			lastPaintedVersion = gameObject.getVersion();
			super.paintComponent(g1);
			Graphics2D g = (Graphics2D) g1;

			// Apply shape clip
			g.clip(getShape(0, 0, getChitSize()));

			// Apply transform
			AffineTransform normal = g.getTransform();
			AffineTransform transform = new AffineTransform(normal);
			transform.rotate(rotation * radians_degrees60, TILE_WIDTH >> 1, TILE_HEIGHT >> 1);
			g.setTransform(transform);

			int facingIndex = getFacingIndex();
			if (imageTransparency > 0) {
				int magicRad = CLEARING_RADIUS << 2;
				if (fullDetail) {
					// Draw magic
					Composite old = g.getComposite();
					AlphaComposite composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f);
					g.setComposite(composite);
					for (ClearingDetail detail : clearings[facingIndex]) {
						Color c = detail.getColor();
						if (c != null) {
							g.setColor(c);
							Point p = detail.getPosition();
							g.fillOval(p.x - magicRad, p.y - magicRad, magicRad << 1, magicRad << 1);
						}
					}
					g.setComposite(old);
				}

				// Draw mountains
				int mntRad = CLEARING_RADIUS << 1;
				for (ClearingDetail detail : clearings[facingIndex]) {
					if (detail.getType().equals("mountain")) {
						g.setColor(Color.gray);
						Point p = detail.getPosition();
						g.fillOval(p.x - mntRad, p.y - mntRad, mntRad << 1, mntRad << 1);
					}
				}

				// Enhance magic
				magicRad = CLEARING_RADIUS + 8;
				for (ClearingDetail detail : clearings[facingIndex]) {
					Color c = detail.getColor();
					if (c != null) {
						g.setColor(c);
						Point p = detail.getPosition();
						g.fillOval(p.x - magicRad, p.y - magicRad, magicRad << 1, magicRad << 1);
					}
				}

				if (fullDetail) {
					// Draw black version
					for (ClearingDetail detail : clearings[facingIndex]) {
						g.setColor(Color.black);
						drawClearing(g, detail, CLEARING_RADIUS, false);
						if (detail.isWater()) {
							g.setColor(Color.blue);
							drawClearing(g, detail, CLEARING_RADIUS, true);
						}
						if (detail.isCave()) {
							g.setColor(Color.white);
							drawClearing(g, detail, CLEARING_RADIUS, true);
						}
					}
				}
				for (PathDetail detail : paths[facingIndex]) {
					if (fullDetail) {
						g.setColor(Color.black);
						drawPath(g, detail, CLEARING_RADIUS, false);
					}
					if (detail.isDotted()) {
						if (fullDetail) {
							// Draw dotted lines INSTEAD of color paths for CAVES
							g.setColor(Color.white);
							drawPath(g, detail, CLEARING_RADIUS, true);
						}
						else {
							g.setColor(Color.black);
							drawPath(g, detail, CLEARING_RADIUS - (DRAW_BORDER << 1), false);
						}
					}
					else {
						g.setColor(detail.getColor());
						drawPath(g, detail, CLEARING_RADIUS - (DRAW_BORDER << 1), false);
					}
				}

				// Add Color
				for (ClearingDetail detail : clearings[facingIndex]) {
					if (detail.isCave()) {
						g.setColor(Color.black);
					}
					else {
						g.setColor(MagicRealmColor.TAN);
					}
					drawClearing(g, detail, CLEARING_RADIUS - DRAW_BORDER, false);
					// tt = new TextType(detail.getNumString(),(CLEARING_RADIUS-2)<<1,"BIG_BOLD");
					// tt.draw(g,detail.getPosition().x-CLEARING_RADIUS,detail.getPosition().y-tt.getHeight(g),true,Color.white);
				}
			}

			// Overlay image
			if (imageTransparency < 100) {
				String imagePath = null;
				if (calendar!=null) {
					String seasonName = calendar.getSeasonName(game.getMonth());
					imagePath = tileImagePath[facingIndex].get(seasonName);
				}
				if (imagePath==null) {
					imagePath = tileImagePath[facingIndex].get(DEFAULT_IMAGE_PATH);
				}
				ImageIcon imageIcon = IconFactory.findIcon(imagePath); // don't cache the image - no need
				if (iconDimensions == null) {
					iconDimensions = new Dimension(imageIcon.getIconWidth(), imageIcon.getIconHeight());
				}
				if (imageTransparency > 0) {
					Composite normalComposite = g.getComposite();
					g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (1f - (imageTransparency / 100f))));
					g.drawImage(imageIcon.getImage(), 0, 0, null);
					g.setComposite(normalComposite);
				}
				else {
					g.drawImage(imageIcon.getImage(), 0, 0, null);
				}
			}

			String boardNumber = gameObject.getThisAttribute(Constants.BOARD_NUMBER);
			if (boardNumber != null) {
				int quarter = TILE_WIDTH >> 2;
				int x = TILE_WIDTH - quarter - 20;
				int y = TILE_HEIGHT - 50;
				g.setColor(Color.red);
				g.fillOval(x, y, 30, 30);
				TextType tt = new TextType(boardNumber, quarter, "BIG_BOLD");
				tt.draw(g, x + 7, y + 1, Alignment.Left, Color.black);
			}
			// UNCOMMENT THIS SECTION TO DRAW TEXT ON TILES
			// TextType tt = new TextType(gameObject.getName(),TILE_WIDTH,"BIG_BOLD");
			// tt.draw(g,0,TILE_HEIGHT-40,true,MagicRealmColor.YELLOW);
			//			
			// for (Iterator i=clearings[facingIndex].iterator();i.hasNext();) {
			// ClearingDetail detail = (ClearingDetail)i.next();
			// tt = new TextType(detail.getNumString(),(CLEARING_RADIUS-2)<<1,"CLEARING_FONT");
			// tt.draw(g,detail.getPosition().x-CLEARING_RADIUS,detail.getPosition().y-tt.getHeight(g),true);
			// }

			g.setTransform(normal);
			g.setClip(null);
		}
	}

	public void drawEmbellishments(Graphics g1, ChitDisplayOption displayOption) {
		int facingIndex = getFacingIndex();

		Graphics2D g = (Graphics2D) g1;
		// Add contained chits
		int offset = 0;
		HashMap clearingCount = new HashMap();
		drawHold(g, gameObject.getHold(), offset, clearingCount, displayOption);

		// Highlight Tile (if marked)
		if (marked) {
			g.setColor(markColor);
			g.setStroke(new BasicStroke(12));
			Shape shape = getShape(lastPaintLocation.x + 12, lastPaintLocation.y + 12, getChitSize() - 24);
			g.draw(shape);
		}

		// Highlight Clearings (if any are marked)
		for (ClearingDetail detail : clearings[facingIndex]) {
			if (detail.isMarked()) {
				g.setColor(detail.getMarkColor());
				Point p = detail.getAbsolutePosition();
				Shape cShape = getClearingShape(p, CLEARING_RADIUS);
				g.setStroke(new BasicStroke(3));
				g.draw(cShape);
			}
		}
		
		// Highlight Map Edges (if any are marked)
		boolean didClip = false;
		for (PathDetail path : paths[facingIndex]) {
			if (path.connectsToMapEdge()) {
				ClearingDetail detail = path.getEdgeAsClearing();
				if (detail.isMarked()) {
					if (!didClip) {
						Shape shape = getShape(lastPaintLocation.x, lastPaintLocation.y, getChitSize());
						g.setClip(shape);
						didClip = true;
					}
					g.setColor(detail.getMarkColor());
					Point p = detail.getAbsolutePosition();
					Shape cShape = getClearingShape(p, CLEARING_RADIUS-15);
					g.setStroke(new BasicStroke(3));
					g.draw(cShape);
				}
			}
		}
		if (didClip) {
			g.setClip(null);
		}
	}

	public Point getOffroadPoint() {
		int facingIndex = getFacingIndex();
		if (lastOffroadPaintLocation[facingIndex] == null) {
			lastOffroadPaintLocation[facingIndex] = convertPoint(new Point(offroadPos[facingIndex].x, offroadPos[facingIndex].y));
		}
		return lastOffroadPaintLocation[facingIndex];
	}

	protected void drawHold(Graphics2D g, ArrayList<GameObject> hold, int offset, HashMap clearingCount, ChitDisplayOption displayOption) {
		Point offroad = new Point(getOffroadPoint());
		offroad.x += lastPaintLocation.x;
		offroad.y += lastPaintLocation.y;
		
		ArrayList<RealmComponent> componentsToDraw = new ArrayList<>();
		
		if (displayOption.tileBewitchingSpells) {
			SpellMasterWrapper spellMaster = SpellMasterWrapper.getSpellMaster(getGameObject().getGameData());
			ArrayList<SpellWrapper> spells = spellMaster.getAffectingSpells(getGameObject());
			for (SpellWrapper spell:spells) {
				RealmComponent rc = RealmComponent.getRealmComponent(spell.getGameObject());
				componentsToDraw.add(rc);
			}
		}
		
		if (showBorderlandConnectedClearings) {
			for (ClearingDetail c:getClearings()) {
				if (!c.isConnectsToBorderland()) {
					g.setColor(Color.red);
					Point p = c.getAbsolutePosition();
					g.fillOval(p.x-50,p.y-50,100,100);
				}
				else {
					g.setColor(Color.green);
					Point p = c.getAbsolutePosition();
					g.fillOval(p.x-50,p.y-50,100,100);
				}
			}
		}
				
		// Now do the hold
		for (GameObject obj : hold) {
			RealmComponent rc = RealmComponent.getRealmComponent(obj);
			if (rc == null) {
				System.err.println("No RealmComponent found for " + obj.getName() + " during TileComponent.drawHold?!?");
				continue;
			}
			if (displayOption.okayToDraw(rc)) {
				componentsToDraw.add(rc);
			}
			if (rc.isTreasureLocation() && !rc.isCacheChit() && displayOption.siteCards) {
				// Check TLs for face up SITE CARDS, cuz those should be painted too
				for (GameObject thing : rc.getGameObject().getHold()) {
					RealmComponent trc = RealmComponent.getRealmComponent(thing);
					if (trc.isTreasure()) {
						TreasureCardComponent treasure = (TreasureCardComponent) trc;
						if (treasure.isFaceUp()) {
							componentsToDraw.add(treasure);
						}
					}
				}
			}
			else if (rc.isPlayerControlledLeader()) {
				CharacterWrapper leader = new CharacterWrapper(rc.getGameObject());
				componentsToDraw.addAll(leader.getFollowingHirelings());
			}
		}

		// Biggest ones on the bottom
		Collections.sort(componentsToDraw);

		for (RealmComponent rc : componentsToDraw) {
			int w = rc.getSize().width;
			int h = rc.getSize().height;

			TileLocation loc;
			if (rc.isSpell()) {
				loc = new TileLocation(this);
			}
			else {
				loc = ClearingUtility.getTileLocation(rc.getGameObject());
			}
			if (loc != null) { // Why would this ever be null?
				if (rc instanceof StateChitComponent) {
					StateChitComponent state = (StateChitComponent) rc;
					if (!state.hasBeenSeen()) {
						loc.clearing = null;
					}
				}
				if (!loc.hasClearing()) { // flying
					if (loc.isBetweenTiles()) {
						Point c1 = new Point(lastPaintLocation.x + (iconDimensions.width >> 1), lastPaintLocation.y + (iconDimensions.height >> 1));
						TileComponent otherTile = loc.getOther().tile;
						Point c2 = new Point(otherTile.lastPaintLocation.x + (iconDimensions.width >> 1), otherTile.lastPaintLocation.y + (iconDimensions.height >> 1));
						Point p = GraphicsUtil.midPoint(c1, c2);
						rc.paint(g.create(p.x - (w >> 1) - offset, p.y - (h >> 1) - offset, rc.getSize().width, rc.getSize().height));
					}
					else {
						rc.paint(g.create(offroad.x - (w >> 1) - offset, offroad.y - (h >> 1) - offset, rc.getSize().width, rc.getSize().height));
						offset += CHIT_PLACEMENT_OFFSET;
					}
				}
				else {
					String numString = loc.clearing.getNumString();
					Integer n = (Integer)clearingCount.get(numString);
					int count = n==null?0:n.intValue();
					int shift = count * CHIT_PLACEMENT_OFFSET;
//					int index = loc.clearing.getNum() - 1; // 0 through 5
//					int shift = clearingCount[index] * CHIT_PLACEMENT_OFFSET;
					Point p = loc.clearing.getAbsolutePosition();
					if (p == null) {
						if (!emergencyUpdateCalled) {
							emergencyUpdateCalled = true;
							forceClearingPositionUpdate(true);
							p = loc.clearing.getAbsolutePosition();
						}
					}
					if (loc.isBetweenClearings()) {
						ClearingDetail self  = loc.clearing.correctSide();
						ClearingDetail other = loc.getOther().clearing.correctSide();
						if (PATH_DEBUG) System.err.println("[PATH-DBG] paint isBetweenClearings: self=" + clearingKey(self) + " other=" + clearingKey(other) + " piece=" + rc.getGameObject().getName());
						ClearingPath cp = getClearingPath(self, other);
						if (cp != null) {
							if (PATH_DEBUG) System.err.println("[PATH-DBG] paint: using arc mid=" + cp.mid + " for " + rc.getGameObject().getName());
							p = cp.mid;
						} else {
							Point fallback = GraphicsUtil.midPoint(p, other.getAbsolutePosition());
							if (PATH_DEBUG) System.err.println("[PATH-DBG] paint FALLBACK straight-line midpoint=" + fallback + " for " + rc.getGameObject().getName() + " — getClearingPath returned null");
							p = fallback;
						}
					}
					if (p != null) {
						// if (rc==null) throw new IllegalStateException("rc is null!?!");
						// if (p==null) throw new IllegalStateException("p is null!?!");
						rc.paint(g.create(p.x - (w >> 1) - shift, p.y - (h >> 1) - shift, w, h));
						clearingCount.put(numString,count+1);
//						clearingCount[index]++;
					}
					else {
						System.err.println("p is null for " + rc.getGameObject().getName());
					}
				}
			}
			else {
				System.err.println("TileComponent:  TileLocation for " + rc.getGameObject().getName() + " is null?!?!");
			}
		}
	}

	public ArrayList<RealmComponent> getOffroadRealmComponents() {
		ArrayList<RealmComponent> found = new ArrayList<>();
		for (GameObject obj : gameObject.getHold()) {
			RealmComponent goc = RealmComponent.getRealmComponent(obj);
			String clearingNum = obj.getThisAttribute("clearing");
			if (goc instanceof StateChitComponent) {
				StateChitComponent state = (StateChitComponent) goc;
				if (!state.isFaceUp()) {
					continue;
				}
			}
			if (clearingNum == null) {
				found.add(goc);
			}
		}
		return found;
	}

	/**
	 * Returns a collection of all RealmComponents in this clearing. It does not directly return objects contained by other objects, except for RedSpecialChitComponent and TWT Sites
	 */
	public ArrayList<RealmComponent> getRealmComponentsAt(int clearing) {
		ArrayList<RealmComponent> found = new ArrayList<>();
		ArrayList<GameObject> hold = new ArrayList<>(gameObject.getHold());
		for (GameObject obj : hold) {
			if (!obj.hasThisAttribute("otherClearing")) { // ignore components that are partway
				RealmComponent goc = RealmComponent.getRealmComponent(obj);
				String clearingNum = obj.getThisAttribute("clearing");
				if (goc.isRedSpecial()) {
					ArrayList<GameObject> innerHold = new ArrayList<>(obj.getHold());
					for (GameObject chit : innerHold) {
						String innerClearingNum = chit.getThisAttribute("clearing");
						if (innerClearingNum != null && innerClearingNum.equals(String.valueOf(clearing))) {
							StateChitComponent innerState = (StateChitComponent) RealmComponent.getRealmComponent(chit);
							found.add(innerState);
						}
					}
				}
				if (clearingNum != null && clearingNum.equals(String.valueOf(clearing))) {
					found.add(goc);
				}
			}
		}
		return found;
	}
	
	public ArrayList<RealmComponent> getRealmComponentsBetweenClearing(int clearing) {
		ArrayList<RealmComponent> found = new ArrayList<>();
		ArrayList<GameObject> hold = new ArrayList<>(gameObject.getHold());
		for (GameObject obj : hold) {
			if (obj.hasThisAttribute("otherClearing")) { // only components that are partway
				RealmComponent goc = RealmComponent.getRealmComponent(obj);
				String clearingNum = obj.getThisAttribute("clearing");
				if (clearingNum != null && clearingNum.equals(String.valueOf(clearing))) {
					found.add(goc);
				}
			}
		}
		return found;
	}

	/**
	 * Returns a collection of chits that can be shown to the player when they get the "Clues" result on a search table.
	 */
	public Collection<StateChitComponent> getClues() {
		ArrayList<StateChitComponent> clues = new ArrayList<>();
		for (GameObject obj : gameObject.getHold()) {
			RealmComponent goc = RealmComponent.getRealmComponent(obj);
			if (goc instanceof StateChitComponent) {
				StateChitComponent state = (StateChitComponent) goc;
				if (state.isRedSpecial()) {
					for (GameObject chit : obj.getHold()) {
						StateChitComponent innerState = (StateChitComponent) RealmComponent.getRealmComponent(chit);
						if (innerState.isFaceDown()) {
							clues.add(innerState);
						}
					}
				}
				if (state.isFaceDown()) { // only return face down chits! (who wants a clues result for face up chits!!)
					clues.add(state);
				}
			}
		}
		return clues;
	}

	private static Ellipse2D.Float getClearingShape(Point p, int radius) {
		int diam = radius << 1;
		return new Ellipse2D.Float(p.x - radius, p.y - radius, diam, diam);
	}

	private static void drawClearing(Graphics2D g, ClearingDetail detail, int radius, boolean dottedBorder) {
		Point p = detail.getPosition();
		Shape shape = getClearingShape(p, radius);
		if (dottedBorder) {
			g.setStroke(new BasicStroke(2, 0, 0, 1, dash_style, 0));
			g.draw(shape);
		}
		else {
			g.setStroke(new BasicStroke(1));
			g.fill(shape);
		}
	}

	private static void drawPath(Graphics2D g, PathDetail detail, int size, boolean dottedBorder) {
		Shape shape = detail.getShape();
		Stroke stroke = new BasicStroke(detail.isNarrow() ? (size >> 1) : size);
		if (dottedBorder) {
			shape = stroke.createStrokedShape(shape);
			g.setStroke(new BasicStroke(2, 0, 0, 1, dash_style, 0));
			g.draw(shape);
		}
		else {
			g.setStroke(stroke);
			g.draw(shape);
		}
	}

	public ArrayList<StateChitComponent> setChitsFaceUp() {
		return setChitsFacing(true);
	}

	public void setChitsFaceDown() {
		setChitsFacing(false);
	}

	/**
	 * @return true if any Character is in this tile
	 */
	public boolean holdsCharacter() {
		for (GameObject go : gameObject.getHold()) {
			RealmComponent roc = RealmComponent.getRealmComponent(go);
			if (roc.isPlayerControlledLeader()) {
				return true;
			}
		}
		return false;
	}

	public void resetChitsSummoned() {
		ArrayList<GameObject> hold = new ArrayList<>(gameObject.getHold()); // to prevent concurrent modification when red specials are revealed
		for (GameObject go : hold) {
			RealmComponent roc = RealmComponent.getRealmComponent(go);
			if (roc instanceof StateChitComponent) {
				StateChitComponent state = (StateChitComponent) roc;
				state.clearSummonedToday();
			}
		}
	}

	private ArrayList<StateChitComponent> setChitsFacing(boolean up) {
		ArrayList<StateChitComponent> flipped = new ArrayList<>();
		ArrayList<GameObject> hold = new ArrayList<>(gameObject.getHold()); // to prevent concurrent modification when red specials are revealed
		for (GameObject go : hold) {
			RealmComponent roc = RealmComponent.getRealmComponent(go);
			if (roc instanceof StateChitComponent) {
				StateChitComponent state = (StateChitComponent) roc;
				if (up!=state.isFaceUp()) {
					flipped.add(state);
					if (up) {
						state.setFaceUp();
					}
					else {
						state.setFaceDown();
					}
				}
			}
		}
		needsRepaint = true;
		return flipped;
	}

	public void setAlwaysPaint(boolean alwaysPaint) {
		this.alwaysPaint = alwaysPaint;
	}

	/**
	 * @return Returns the rotation.
	 */
	public int getRotation() {
		return rotation;
	}

	public void clearAdjacentTiles() {
		edgeTiles.clear();
		adjacencyInitAttempted = false;
	}
	public void putAdjacentTile(String rotatedEdge, TileComponent c) {
		edgeTiles.put(rotatedEdge, c);
	}

	private void ensureAdjacentTiles() {
		if (!edgeTiles.isEmpty() || adjacencyInitAttempted) return;
		adjacencyInitAttempted = true;
		GameObject go = getGameObject();
		if (go!=null && go.getGameData()!=null) {
			ClearingUtility.initAdjacentTiles(go.getGameData());
		}
	}

	public TileComponent getAdjacentTile(String rotatedEdge) {
		ensureAdjacentTiles();
		return edgeTiles.get(rotatedEdge);
	}

	public Collection<TileComponent> getAllAdjacentTiles() {
		ensureAdjacentTiles();
		return edgeTiles.values();
	}

	public int getEdgeTileCount() {
		ensureAdjacentTiles();
		return edgeTiles.size();
	}

	public void flip() {
		super.flip();
		gameObject.bumpVersion(); // Still having issues where other players aren't seeing a tile flip. This should solve that.
		needsRepaint = true;
		energizeItems();
	}

	/**
	 * Used when building a map
	 */
	public void doRepaint() {
		needsRepaint = true;
	}

	public boolean areMarkedClearings() {
		for (ClearingDetail detail : clearings[getFacingIndex()]) {
			if (detail.isMarked()) {
				return true;
			}
		}
		return false;
	}

	public ArrayList<PathDetail> getHiddenPaths() {
		return getHiddenPaths(false,false);
	}
	public ArrayList<PathDetail> getHiddenPaths(boolean currentSideOnly) {
		return getHiddenPaths(currentSideOnly,false);
	}
	public ArrayList<PathDetail> getHiddenPaths(boolean currentSideOnly, boolean otherSideOnly) {
		ArrayList<PathDetail> list = new ArrayList<PathDetail>();
		for (int side = 0; side < 2; side++) {
			if (currentSideOnly && side!=getFacingIndex()) continue;
			if (otherSideOnly && side==getFacingIndex()) continue;
			for (PathDetail path : paths[side]) {
				if (path.isHidden()) {
					list.add(path);
				}
			}
		}
		return list;
	}

	public ArrayList<PathDetail> getSecretPassages() {
		return getSecretPassages(false,false);
	}
	public ArrayList<PathDetail> getSecretPassages(boolean currentSideOnly) {
		return getSecretPassages(currentSideOnly,false);
	}
	public ArrayList<PathDetail> getSecretPassages(boolean currentSideOnly,boolean otherSideOnly) {
		ArrayList<PathDetail> list = new ArrayList<PathDetail>();
		for (int side = 0; side < 2; side++) {
			if (currentSideOnly && side!=getFacingIndex()) continue;
			if (otherSideOnly && side==getFacingIndex()) continue;
			for (PathDetail path : paths[side]) {
				if (path.isSecret()) {
					list.add(path);
				}
			}
		}
		return list;
	}
	
	public ArrayList<String> getChitDescriptionList() {
		// The following will be a concatenated string that contains tilename and all state chit names:
		// For example:
		// high pass:ruins:lost city:hoard:lair:patter:flutter:ruins c
		//
		// If playing multiple boards, those designations will appear too
		// high pass:ruins:lost city:hoard b:lair:patter b:flutter:ruins c b
		ArrayList<String> list = new ArrayList<String>();
		
		list.add(getTileNameNoBoard().toLowerCase());
		ArrayList<GameObject> hold = new ArrayList<>(gameObject.getHold());
		for (GameObject go : hold) {
			RealmComponent roc = RealmComponent.getRealmComponent(go);
			if (roc instanceof StateChitComponent) {
				StateChitComponent state = (StateChitComponent) roc;
				if (state.hasBeenSeen()) {
					list.addAll(getChitDescriptionList(state));
				}
			}
		}

		return list;
	}

	/**
	 * Recursive method for retrieving all held state chit names
	 */
	private ArrayList<String> getChitDescriptionList(StateChitComponent state) {
		ArrayList<String> list = new ArrayList<String>();
		String name = state.getGameObject().getName().toLowerCase();
		list.add(name);
		if (state instanceof WarningChitComponent) {
			// truncate letter on warning chits, so that (for example) "ruins m" and "ruins" are both returned
			list.add(name.substring(0,name.length()-2));
		}
		
		for (GameObject go : state.getGameObject().getHold()) {
			RealmComponent roc = RealmComponent.getRealmComponent(go);
			if (roc instanceof StateChitComponent) {
				StateChitComponent st = (StateChitComponent) roc;
				list.addAll(getChitDescriptionList(st));
			}
		}
		return list;
	}

	/**
	 * @return Returns the marked.
	 */
	public boolean isMarked() {
		return marked;
	}

	/**
	 * @param marked The marked to set.
	 */
	public void setMarked(boolean val) {
		marked = val;
		setMarkColor(DEFAULT_MARK_COLOR);
	}

	public Color getMarkColor() {
		return markColor;
	}

	public void setMarkColor(Color markColor) {
		this.markColor = markColor;
	}

	/**
	 * All sources of color in the tile
	 */
	public ArrayList<ColorMagic> getAllSourcesOfColor() {
		ArrayList<ColorMagic> list = new ArrayList<ColorMagic>();
		for (ClearingDetail clearing:getClearings()) {
			list.addAll(clearing.getAllSourcesOfColor(true));
		}
		for (RealmComponent rc:getOffroadRealmComponents()) {
			list.addAll(SpellUtility.getSourcesOfColor(rc));
		}
		return list;
	}
	public ArrayList<RealmComponent> getAllClearingComponents() {
		ArrayList<RealmComponent> ret = new ArrayList<RealmComponent>();
		for (ClearingDetail clearing:getClearings()) {
			ret.addAll(clearing.getClearingComponents());
		}
		return ret;
	}
	public ImageIcon getFaceUpIcon() {
		return getRepresentativeIconBigger();
	}

	public ImageIcon getMediumIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getImage().getScaledInstance(57,50, Image.SCALE_SMOOTH));
		alwaysPaint = ap;
		return icon;
	}
	public ImageIcon getRepresentativeIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getImage().getScaledInstance(86, 75, Image.SCALE_DEFAULT));
		alwaysPaint = ap;
		return icon;
	}
	public ImageIcon getRepresentativeIconBigger() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getImage().getScaledInstance(86<<1, 75<<1, Image.SCALE_DEFAULT));
		alwaysPaint = ap;
		return icon;
	}
	public ImageIcon getTilePickIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getImage().getScaledInstance(86<<1, 75<<1, Image.SCALE_DEFAULT));
		alwaysPaint = ap;
		return icon;
	}
	public ImageIcon getTilePickFlipIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getFlipSideImage().getScaledInstance(86<<1, 75<<1, Image.SCALE_DEFAULT));
		alwaysPaint = ap;
		return icon;
	}

	public ImageIcon getRepresentativeFullSizeIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getImage());
		alwaysPaint = ap;
		return icon;
	}

	public ImageIcon getRepresentativeFullSizeFlipIcon() {
		boolean ap = alwaysPaint;
		alwaysPaint = true;
		ImageIcon icon = new ImageIcon(getFlipSideImage());
		alwaysPaint = ap;
		return icon;
	}

	public Rectangle getLastPaintLocation() {
		return lastPaintLocation;
	}

	public boolean isValley() {
		if( this.getGameObject().getThisAttribute(RealmComponent.TILE_TYPE).equals("V")){return true;}
		return false;
	}
	
	public void freezeWaterClearings() {
		changeTypeOfClearings(NORMAL_INDEX, gameObject.getAttributeBlock("normal"),"water","frozen_water");
		changeTypeOfClearings(ENCHANTED_INDEX, gameObject.getAttributeBlock("enchanted"),"water","frozen_water");
		initSide(NORMAL_INDEX, gameObject.getAttributeBlock("normal"));
		initSide(ENCHANTED_INDEX, gameObject.getAttributeBlock("enchanted"));
	}
	
	public void meltFrozenWaterClearings() {
		changeTypeOfClearings(NORMAL_INDEX, gameObject.getAttributeBlock("normal"),"frozen_water","water");
		changeTypeOfClearings(ENCHANTED_INDEX, gameObject.getAttributeBlock("enchanted"),"frozen_water","water");
		initSide(NORMAL_INDEX, gameObject.getAttributeBlock("normal"));
		initSide(ENCHANTED_INDEX, gameObject.getAttributeBlock("enchanted"));
	}
	
	private void changeTypeOfClearings(int side, Hashtable hash,String from,String to) {
		for (int i = 1; i <= 6; i++) {
			String typeKey = "clearing_" + i + "_type";
			String type = (String)hash.get(typeKey);
			if (type != null && type.matches(from)) {
				gameObject.setAttribute("normal", typeKey, to);
			}
		}
	}
	
	private void energizeItems() {
		for (ClearingDetail cl : getClearings()) {
			cl.energizeItems();
		}
	}
	
	public static void addThorns(TileComponent tile1, String num1, TileComponent tile2, String num2) {
		if (tile1.equals(tile2)) {
			String string1 = num1+"_"+num2;
			String string2 = num2+"_"+num1;
			ArrayList<String> list = tile1.getGameObject().getThisAttributeList(Constants.THORNS);
			if (list==null||!list.contains(string1)) tile1.getGameObject().addThisAttributeListItem(Constants.THORNS,string1);
			if (list==null||!list.contains(string2)) tile1.getGameObject().addThisAttributeListItem(Constants.THORNS,string2);
		} else {
			ClearingDetail clearing1 = tile1.getClearing(num1);
			ClearingDetail clearing2 = tile2.getClearing(num2);
			String edgeName1 = ClearingUtility.getEdgeNameBetweenClearings(clearing2,clearing1);
			String edgeName2 = ClearingUtility.getEdgeNameBetweenClearings(clearing1,clearing2);
			String string1 = num1+"_"+edgeName1;
			String string2 = num2+"_"+edgeName2;
			ArrayList<String> list1 = tile1.getGameObject().getThisAttributeList(Constants.THORNS);
			ArrayList<String> list2 = tile2.getGameObject().getThisAttributeList(Constants.THORNS);
			if (list1==null||!list1.contains(string1)) tile1.getGameObject().addThisAttributeListItem(Constants.THORNS,string1);
			if (list2==null||!list2.contains(string2)) tile2.getGameObject().addThisAttributeListItem(Constants.THORNS,string2);
		}
	}
	
	public static void removeThorns(TileComponent tile1, String num1, TileComponent tile2, String num2) {
		if (tile1.equals(tile2)) {
			String string1 = num1+"_"+num2;
			String string2 = num2+"_"+num1;
			ArrayList<String> list = tile1.getGameObject().getThisAttributeList(Constants.THORNS);
			if (list==null||!list.contains(string1)) tile1.getGameObject().addThisAttributeListItem(Constants.THORNS,string1);
			if (list==null||!list.contains(string2)) tile1.getGameObject().addThisAttributeListItem(Constants.THORNS,string2);
		} else {
			ClearingDetail clearing1 = tile1.getClearing(num1);
			ClearingDetail clearing2 = tile2.getClearing(num2);
			String edgeName1 = ClearingUtility.getEdgeNameBetweenClearings(clearing1,clearing2);
			String edgeName2 = ClearingUtility.getEdgeNameBetweenClearings(clearing2,clearing1);
			tile1.getGameObject().removeThisAttributeListItem(Constants.THORNS, num1+"_"+edgeName1);
			tile2.getGameObject().removeThisAttributeListItem(Constants.THORNS, num2+"_"+edgeName2);
		}
		
		if (tile1.getGameObject().hasThisAttribute(Constants.THORNS) && tile1.getGameObject().getThisAttributeList(Constants.THORNS).isEmpty()) {
			tile1.getGameObject().removeThisAttribute(Constants.THORNS);
		}
		if (tile2.getGameObject().hasThisAttribute(Constants.THORNS) && tile2.getGameObject().getThisAttributeList(Constants.THORNS).isEmpty()) {
			tile2.getGameObject().removeThisAttribute(Constants.THORNS);
		}
	}
}