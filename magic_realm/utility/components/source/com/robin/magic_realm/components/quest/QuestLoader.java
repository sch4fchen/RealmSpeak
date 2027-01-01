package com.robin.magic_realm.components.quest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;

import javax.swing.ImageIcon;

import com.robin.game.objects.*;
import com.robin.general.io.FileUtilities;
import com.robin.general.io.ZipUtilities;
import com.robin.general.swing.IconFactory;
import com.robin.general.swing.ImageCache;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;
import com.robin.magic_realm.components.wrapper.HostPrefWrapper;

public class QuestLoader {
	private static int questCount = -1;

	public static boolean hasQuestsToLoad(CharacterWrapper character, HostPrefWrapper hostPrefs) {
		return getQuestCount(character, hostPrefs) > 0;
	}

	public static int getQuestCount(CharacterWrapper character, HostPrefWrapper hostPrefs) {
		if (questCount == -1) {
			questCount = findAvailableQuests(character, hostPrefs).size();
		}
		return questCount;
	}

	public static ArrayList<Quest> findAvailableQuests(CharacterWrapper character, HostPrefWrapper hostPrefs) {
		GamePool pool = new GamePool(character.getGameData().getGameObjects());
		ArrayList<String> query = new ArrayList<>();
		query.add(RealmComponent.QUEST);
		query.add("!"+Quest.STATE);
		ArrayList<GameObject> allUnassingedQuests = pool.find(query);
		ArrayList<Quest> quests = new ArrayList<>();
		for (GameObject go : allUnassingedQuests) {
			Quest quest = new Quest(go);
			if (quest.canChooseQuest(character, hostPrefs)) {
				if (hostPrefs.isUsingQuestCards() || (hostPrefs.isUsingBookOfQuests() && !quest.isEvent()) || hostPrefs.isUsingGuildQuests()) {
					quests.add(quest);
				}
			}
		}
		return quests;
	}
	
	private static String getQuestFolderPath() {
		String questFolderPath = "./quests/"; // default
		if (System.getProperty("questFolder") != null) {
			questFolderPath = System.getProperty("questFolder") + File.separator;
		}
		return questFolderPath;
	}
	
	public static Quest loadQuestByName(String name) {
		for(Quest quest:loadAllQuestsFromQuestFolder()) {
			if (quest.getName().equals(name)) return quest;
		}
		return null;
	}

	public static ArrayList<Quest> loadAllQuestsFromQuestFolder() {
		ArrayList<Quest> quests = new ArrayList<>();
		File questFolder = new File(getQuestFolderPath());
		if (questFolder.isDirectory() && questFolder.exists()) {
			File[] questFile = questFolder.listFiles();
			for (int i = 0; i < questFile.length; i++) {
				if (questFile[i].getAbsolutePath().endsWith(".rsqst")) {
					Quest quest = loadQuest(questFile[i].getAbsolutePath());
					if (quest!=null) {
						quest.autoRepair(); // Just in case
						quests.add(quest);
					}
				}
			}
		}
		return quests;
	}

	private static Quest loadQuest(String filePath) {
		GameData data = new GameData();
		data.ignoreRandomSeed = true;
		File file = new File(filePath);
		if (data.zipFromFile(file)) {
			Quest quest = new Quest(data.getGameObjects().iterator().next());
			if (quest.isValid()) {
				quest.filepath = filePath; // This is just here so that the builder can save a quest it just loaded for viewDeck() - not guaranteed!
				try {
					unzipAndSaveImagesToCache(file);
				} catch (Exception e) {
					e.printStackTrace();
				}
				return quest;
			}
		}
		return null;
	}
	
	public static void unzipAndSaveImagesToCache(File file) throws Exception {
		File tempDir;
		try {
			tempDir = Files.createTempDirectory("rsqst_").toFile();
		} catch (IOException ex) {
			throw new Exception("Unable to create temp dir for "+file.getAbsolutePath()+": "+ex);
		}
		File[] files = ZipUtilities.unzip(file, tempDir);
		if (files==null) {
			throw new Exception("Unable to open "+file.getAbsolutePath()+":  "+ZipUtilities.lastError);
		}
		// Make sure all the files will be deleted no matter what happens
		for (int i=0;i<files.length;i++) {
			files[i].deleteOnExit();
		}
		tempDir.deleteOnExit();
		
		for (File imageFile : files) {
			String filename = FileUtilities.getFilename(imageFile,true);
			if (filename.indexOf(QuestConstants.CUSTOM_QUEST_PATH)>=0) {
				ImageIcon icon = IconFactory.findIcon(imageFile.getAbsolutePath());
				String iconFolder = QuestConstants.CUSTOM_ASSETS_PATH;
				String iconName = filename;
			    int dotIndex = filename.lastIndexOf('.');
			    if (dotIndex > 0) {
			    	iconName = filename.substring(0, dotIndex);
			    }
				String iconPath = iconFolder+"/"+iconName;
				if (!ImageCache.iconExists(iconPath)) {
					ImageCache._placeImage(iconPath,icon);
				}
				imageFile.delete();
			}
		}
	}
	
	public static ArrayList<Quest> loadAllQuestImagesFromQuestFolder() {
		ArrayList<Quest> quests = new ArrayList<>();
		File questFolder = new File(getQuestFolderPath());
		if (questFolder.isDirectory() && questFolder.exists()) {
			File[] questFile = questFolder.listFiles();
			for (int i = 0; i < questFile.length; i++) {
				if (questFile[i].getAbsolutePath().endsWith(".rsqst")) {
					try {
						unzipAndSaveImagesToCache(questFile[i]);
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
			}
		}
		return quests;
	}
}