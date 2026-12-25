package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.game.objects.GamePool;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.swing.RealmComponentOptionChooser;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkDwelling extends QuestReward {
	
	public static final String DWELLING_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_DWELLING = "_choose_dwelling";
	public static final String RANDOM_DWELLING = "_rnd_dwelling";
	public static final String REMOVE = "_rmv_mrk";
	public static final String GENERAL_DWELLINGS_ONLY = "general_dwellings";
	public static final String NON_GENERAL_DWELLINGS_ONLY = "non_general_dwellings";
	
	public QuestRewardMarkDwelling(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> dwellings;
		if (charactersClearingOnly()) {
			TileLocation current = character.getCurrentLocation();
			if (!current.isInClearing()) return;
			dwellings = new ArrayList<>();
			for (RealmComponent rc : current.clearing.getClearingComponents()) {
				if (rc.isDwelling()) {
					dwellings.add(rc.getGameObject());
				}
			}
		} else if (charactersTileOnly()) {
			TileLocation current = character.getCurrentLocation();
			dwellings = new ArrayList<>();
			for (ClearingDetail cl : current.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isDwelling()) {
						if (generalDwellingsOnly() && !rc.isGeneralDwelling()) continue;
						if (nonGeneralDwellingsOnly() && rc.isGeneralDwelling()) continue;
						dwellings.add(rc.getGameObject());
					}
				}
			}
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			dwellings = pool.find(RealmComponent.DWELLING);
		}
		String regex = getDwellingRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allDwellings = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:dwellings) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				if (!rc.isDwelling()) continue;
				if (generalDwellingsOnly() && !rc.isGeneralDwelling()) continue;
				if (nonGeneralDwellingsOnly() && rc.isGeneralDwelling()) continue;
				if (randomDwelling() || chooseDwelling()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allDwellings.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allDwellings.size() == 0) return;
		if (chooseDwelling()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one dwelling to mark:",false);
			chooser.addGameObjects(allDwellings,false);
			chooser.setVisible(true);
			RealmComponent selectedDwelling = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedDwelling.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedDwelling.getGameObject(),questId);
			}
		}
		if (randomDwelling()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allDwellings.get(RandomNumber.getRandom(allDwellings.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allDwellings.get(RandomNumber.getRandom(allDwellings.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomDwelling() || chooseDwelling()) {
			StringBuffer sb = new StringBuffer();
			if (randomDwelling()) {
				sb.append("Mark a random dwelling");
			} else {
				sb.append("Mark a dwelling");
			}
			if (charactersClearingOnly()) {
				sb.append(" in current clearing");
			}
			if (charactersTileOnly()) {
				sb.append(" in current tile");
			}
			sb.append(".");
			return sb.toString();
		}
		StringBuffer sb = new StringBuffer();
		sb.append("Mark all dwellings");
		if (charactersClearingOnly()) {
			sb.append(" in current clearing");
		}
		if (charactersTileOnly()) {
			sb.append(" in current tile");
		}
		sb.append(" matching the name: "+getDwellingRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkDwelling;
	}
	
	public String getDwellingRegEx() {
		return getString(DWELLING_REGEX);
	}
	
	private Boolean charactersClearingOnly() {
		return getBoolean(CHARACTERS_CLEARING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseDwelling() {
		return getBoolean(CHOOSE_DWELLING);
	}
	
	private Boolean randomDwelling() {
		return getBoolean(RANDOM_DWELLING);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
	
	public boolean generalDwellingsOnly() {
		return getBoolean(GENERAL_DWELLINGS_ONLY);
	}
	
	public boolean nonGeneralDwellingsOnly() {
		return getBoolean(NON_GENERAL_DWELLINGS_ONLY);
	}
}