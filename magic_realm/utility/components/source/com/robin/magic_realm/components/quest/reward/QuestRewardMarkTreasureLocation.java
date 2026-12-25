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

public class QuestRewardMarkTreasureLocation extends QuestReward {
	
	public static final String TREASURE_LOCATION_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_TREASURE_LOCATION = "_choose_tl";
	public static final String RANDOM_TREASURE_LOCATION = "_rnd_tl";
	public static final String REMOVE = "_rmv_mrk";
	public static final String DISCOVERY = "_discovery";
	public static final String TWT_ONLY = "_twt_only";
	public static final String NO_TWT = "_no_twt";
	
	public QuestRewardMarkTreasureLocation(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> treasureLocations;
		if (charactersClearingOnly()) {
			TileLocation current = character.getCurrentLocation();
			if (!current.isInClearing()) return;
			treasureLocations = new ArrayList<>();
			for (RealmComponent rc : current.clearing.getClearingComponents()) {
				if (rc.isTreasureLocation()) {
					treasureLocations.add(rc.getGameObject());
				}
			}
		} else if (charactersTileOnly()) {
			TileLocation current = character.getCurrentLocation();
			treasureLocations = new ArrayList<>();
			for (ClearingDetail cl : current.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isTreasureLocation()) {
						treasureLocations.add(rc.getGameObject());
					}
				}
			}
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			treasureLocations = pool.find(RealmComponent.TREASURE_LOCATION);
		}
		String regex = getTreasureLocationRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allTreasureLocations = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:treasureLocations) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				if (requiresDiscovery() && !character.hasTreasureLocationDiscovery(rc.getName())) continue;
				if (twtOnly() && !go.hasThisAttribute(RealmComponent.TREASURE_WITHIN_TREASURE)) continue;
				if (noTwt() && go.hasThisAttribute(RealmComponent.TREASURE_WITHIN_TREASURE)) continue;
				if (randomTreasureLocation() || chooseTreasureLocation()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allTreasureLocations.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allTreasureLocations.size() == 0) return;
		if (chooseTreasureLocation()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one treasure location to mark:",false);
			chooser.addGameObjects(allTreasureLocations,false);
			chooser.setVisible(true);
			RealmComponent selectedTreasureLocation = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedTreasureLocation.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedTreasureLocation.getGameObject(),questId);
			}
		}
		if (randomTreasureLocation()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allTreasureLocations.get(RandomNumber.getRandom(allTreasureLocations.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allTreasureLocations.get(RandomNumber.getRandom(allTreasureLocations.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomTreasureLocation() || chooseTreasureLocation()) {
			StringBuffer sb = new StringBuffer();
			if (randomTreasureLocation()) {
				sb.append("Mark a random treasure location");
			} else {
				sb.append("Mark a treasure location");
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
		sb.append("Mark all treasure locations");
		if (charactersClearingOnly()) {
			sb.append(" in current clearing");
		}
		if (charactersTileOnly()) {
			sb.append(" in current tile");
		}
		sb.append(" matching the name: "+getTreasureLocationRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkTreasureLocation;
	}
	
	public String getTreasureLocationRegEx() {
		return getString(TREASURE_LOCATION_REGEX);
	}
	
	private Boolean charactersClearingOnly() {
		return getBoolean(CHARACTERS_CLEARING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseTreasureLocation() {
		return getBoolean(CHOOSE_TREASURE_LOCATION);
	}
	
	private Boolean randomTreasureLocation() {
		return getBoolean(RANDOM_TREASURE_LOCATION);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
	
	public boolean requiresDiscovery() {
		return getBoolean(DISCOVERY);
	}
	
	public boolean twtOnly() {
		return getBoolean(TWT_ONLY);
	}
	
	public boolean noTwt() {
		return getBoolean(NO_TWT);
	}
}