package com.robin.magic_realm.components.quest;

public class QuestConstants {
	public static final String DEFAULT_EXTENSION = "rsqst";
	
	public static final String QUEST_ERROR = "QuestError"; // Used to log error messages to the detail log
	
	public static final String KEY_PREFIX = "k";
	public static final String VALUE_PREFIX = "v";
	public static final String SHORT_NAME = "_short_name_";
	public static final String IMAGE = "_image";
	public static final String QUEST_MARK = "_qmark__";
	
	public static final int ALL_VALUE = 999;
	
	public static final String CHOICE = "Player Choice";
	public static final String RANDOM = "Randomly Selected";
	
	public static final String CURRENT = "Current";
	public static final String REMOVE = "Remove";
	
	public static final String ANY = "any";
	public static final String NONE = "none";
	public static final String MEMBER = "member";
	
	//-------------------------------
	
	public static final String FLAG_TESTING = "testing";
	public static final String FLAG_BROKEN = "broken";
	
	public static final String ACTIVATEABLE = "_actvb";
	
	public static final String WORKS_WITH_BOQ = "_rboq";
	public static final String WORKS_WITH_QTR = "_rqtr";
	public static final String WORKS_WITH_SR = "_rsr";
	public static final String BOQ_EVENT = "_boqev";
	public static final String QTR_ALL_PLAY = "_qallp";
	public static final String QTR_SECRET_QUEST = "_secq";
	public static final String CARD_COUNT = "_ccnt";
	public static final String VP_REWARD = "_vprw";
	public static final String FOR_FIGHTERS_GUILD = "_gfgt";
	public static final String FOR_THIEVES_GUILD = "_gthv";
	public static final String FOR_MAGIC_GUILD = "_gmag";
	
	public static final String VARIANT_ORIGINAL = "_vorg";
	public static final String VARIANT_PRUITTS = "_vprt";
	public static final String VARIANT_EXP1 = "_vexp1";
	public static final String VARIANT_SUPER_REALM = "_vsr";
	
	public static final String SINGLE_BOARD = "_b1x";
	public static final String DOUBLE_BOARD = "_b2x";
	public static final String TRIPLE_BOARD = "_b3x";
	
	public static final String CHARACTER_FIGHTER = "_cfgt";
	public static final String CHARACTER_MAGIC = "_cmag";
	public static final String CHARACTER_MALE = "_cmal";
	public static final String CHARACTER_FEMALE = "_cfem";
	public static final String CHARACTER_SPEC_REGEX = "_crgx";
	
	public static final String QUEST_MULTIPLE_USE = "quest_multiple_use";
	
	public static final String DISCARD_ALWAYS = "discard_always";
	public static final String DISCARD_NORMAL = "discard_normal";
	public static final String DISCARD_NEVER = "discard_never";
	
	public static final String MAKRED_VIEW = "marked_view";
	public static final String MAKRED_VIEW_NO_SECRETS = "marked_view_no_secrets";
	public static final String MAKRED_VIEW_LOCATIONS = "marked_view_locations";
	public static final String MAKRED_VIEW_PARENT_CHITS = "marked_parent_chits";
	public static final String MAKRED_VIEW_LOCATIONS_TILE_ONLY = "marked_locations_tile_only";
	public static final String MAKRED_VIEW_TITLE = "marked_view_title";
	//-------------------------------
	
	public static String [] wolfs = new String [] {"Wolf 1","Wolf 2"};
	public static String [] transforms = new String [] {"Tremendous Dragon","Lion","Eagle","Bird","Squirrel","Frog"};
	
	public static String CUSTOM_ASSETS_PATH = "rsqst_assets";
	public static String CUSTOM_QUEST_PATH = "_rsqst_";
	public static String CUSTOM_ICON_PATH_MINOR_CHARACTERS = CUSTOM_QUEST_PATH+"minorCharacter_";
	public static String CUSTOM_IMAGE_PATH = CUSTOM_QUEST_PATH+"image_";
	public static String DEFAULT_MINOR_CHARACTER_ICON_FOLDER = "traveler";
	public static String DEFAULT_MINOR_CHARACTER_ICON_TYPE = "t1";
}