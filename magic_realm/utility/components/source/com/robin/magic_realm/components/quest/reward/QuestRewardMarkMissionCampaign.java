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
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkMissionCampaign extends QuestReward {
	
	public static final String CHIT_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_CHIT = "_choose_chit";
	public static final String RANDOM_CHIT = "_rnd_chit";
	public static final String REMOVE = "_rmv_mrk";
	public static final String INVENTORY = "_inventory";
	public static final String INVENTORY_ONLY = "_inventory_only";
	public static final String NO_MISSIONS = "_no_missions";
	public static final String NO_CAMPAIGNS = "_no_campaigns";
	public static final String NO_TASKS = "_no_tasks";
	
	public QuestRewardMarkMissionCampaign(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> chits = new ArrayList<>();
		if (!inventoryOnly()) {
			if (charactersClearingOnly()) {
				TileLocation current = character.getCurrentLocation();
				if (!current.isInClearing()) return;
				for (RealmComponent rc : current.clearing.getClearingComponents()) {
					if (rc.isRedSpecial()) {
						chits.add(rc.getGameObject());
					}
				}
			} else if (charactersTileOnly()) {
				TileLocation current = character.getCurrentLocation();
				for (ClearingDetail cl : current.tile.getClearings()) {
					for (RealmComponent rc : cl.getClearingComponents()) {
						if (rc.isRedSpecial()) {
							chits.add(rc.getGameObject());
						}
					}
				}
			} else {
				GamePool pool = new GamePool(character.getGameData().getGameObjects());
				chits = pool.find("chit,mission|campaign|task");
			}
		}
		
		if (inventory() || inventoryOnly()) {
			for (GameObject go : character.getInventory()) {
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				if (rc.isRedSpecial()) {
					chits.add(go);
				}
			}
		}
		
		String regex = getChitRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allChits = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:chits) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				if (!go.hasThisAttribute(Constants.MISSION) && !go.hasThisAttribute(Constants.CAMPAIGN) && !go.hasThisAttribute(Constants.TASK)) continue;
				if (go.hasThisAttribute(Constants.MISSION) && noMissions()) continue;
				if (go.hasThisAttribute(Constants.CAMPAIGN) && noCampaigns()) continue;
				if (go.hasThisAttribute(Constants.TASK) && noTasks()) continue;
				if (randomChit() || chooseChit()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allChits.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allChits.size() == 0) return;
		if (chooseChit()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one chit to mark:",false);
			chooser.addGameObjects(allChits,false);
			chooser.setVisible(true);
			RealmComponent selectedChit = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedChit.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedChit.getGameObject(),questId);
			}
		}
		if (randomChit()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allChits.get(RandomNumber.getRandom(allChits.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allChits.get(RandomNumber.getRandom(allChits.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomChit() || chooseChit()) {
			StringBuffer sb = new StringBuffer();
			if (randomChit()) {
				sb.append("Mark a random chit");
			} else {
				sb.append("Mark a chit");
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
		sb.append("Mark all chits");
		if (charactersClearingOnly()) {
			sb.append(" in current clearing");
		}
		if (charactersTileOnly()) {
			sb.append(" in current tile");
		}
		sb.append(" matching the name: "+getChitRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkMissionCampaign;
	}
	
	public String getChitRegEx() {
		return getString(CHIT_REGEX);
	}
	
	private Boolean charactersClearingOnly() {
		return getBoolean(CHARACTERS_CLEARING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	public boolean inventory() {
		return getBoolean(INVENTORY);
	}
	public boolean inventoryOnly() {
		return getBoolean(INVENTORY_ONLY);
	}
	
	private Boolean chooseChit() {
		return getBoolean(CHOOSE_CHIT);
	}
	
	private Boolean randomChit() {
		return getBoolean(RANDOM_CHIT);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
	
	public boolean noMissions() {
		return getBoolean(NO_MISSIONS);
	}
	public boolean noCampaigns() {
		return getBoolean(NO_CAMPAIGNS);
	}
	public boolean noTasks() {
		return getBoolean(NO_TASKS);
	}
}