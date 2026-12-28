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

public class QuestRewardMissionCampaign extends QuestReward {
	
	public static final String CHIT_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_CHIT = "_choose_chit";
	public static final String RANDOM_CHIT = "_rnd_chit";
	public static final String TO_CHARACTER = "_to_character";
	public static final String REQUIRES_MARK = "_req_mrk";
	public static final String REQUIRES_NO_MARK = "_req_no_mrk";
	public static final String ADD_MARK = "_add_mrk";
	public static final String REMOVE_MARK = "_rmv_mrk";
	public static final String INVENTORY = "_inventory";
	public static final String INVENTORY_ONLY = "_inventory_only";
	public static final String NO_MISSIONS = "_no_missions";
	public static final String NO_CAMPAIGNS = "_no_campaigns";
	public static final String NO_TASKS = "_no_tasks";
	
	public QuestRewardMissionCampaign(GameObject go) {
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
				if (requiresNoMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
				if (requiresMark () && Quest.GameObjectHasQuestMark(go,questId)) continue;
				if (randomChit() || chooseChit()) {
					allChits.add(go);
				} else {
					if (addMark()){
						Quest.GameObjectAddQuestMark(go,questId);
					}
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					}
					if (chitToCharacter()) {
						character.getGameObject().add(go);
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
			if (addMark()) {
				Quest.GameObjectAddQuestMark(selectedChit.getGameObject(),questId);
			}
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedChit.getGameObject(),questId);
			}
			if (chitToCharacter()) {
				character.getGameObject().add(selectedChit.getGameObject());
			}
		}
		if (randomChit()) {
			GameObject selectedChit = allChits.get(RandomNumber.getRandom(allChits.size()));
			if (addMark()) {
				Quest.GameObjectAddQuestMark(selectedChit,questId);
			}
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedChit,questId);
			}
			if (chitToCharacter()) {
				character.getGameObject().add(selectedChit);
			}
		}
	}

	public String getDescription() {
		StringBuffer sb = new StringBuffer();
		if (randomChit() || chooseChit()) {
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
		}
		else {
			sb.append("Mark all chits");
			if (charactersClearingOnly()) {
				sb.append(" in current clearing");
			}
			if (charactersTileOnly()) {
				sb.append(" in current tile");
			}
			sb.append(" matching the name: "+getChitRegEx()+".");
		}
		if (chitToCharacter()) {
			sb.append("Chit(s) is given to the character.");
		}
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MissionCampaign;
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
	
	private Boolean chitToCharacter() {
		return getBoolean(TO_CHARACTER);
	}
	
	private Boolean requiresMark() {
		return getBoolean(REQUIRES_MARK);
	}
	private Boolean requiresNoMark() {
		return getBoolean(REQUIRES_NO_MARK);
	}
	private Boolean addMark() {
		return getBoolean(ADD_MARK);
	}
	private Boolean removeMark() {
		return getBoolean(REMOVE_MARK);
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