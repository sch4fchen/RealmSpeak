package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementMissionCampaignLocation extends QuestRequirement {
	
	public static final String CHIT = "_chit";
	public static final String TILE = "_tile";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";
	public static final String INVENTORY = "_inventory";
	public static final String INVENTORY_ONLY = "_inventory_only";
	public static final String NO_MISSIONS = "_no_missions";
	public static final String NO_CAMPAIGNS = "_no_campaigns";
	public static final String NO_TASKS = "_no_tasks";

	public QuestRequirementMissionCampaignLocation(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> chitsToCheck = new ArrayList<>();
		if (!inventoryOnly()) {
			if (currentTile()) {
				if (loc == null || loc.tile == null) return false;
				for (ClearingDetail cl : loc.tile.getClearings()) {
					for (RealmComponent rc : cl.getClearingComponents()) {
						if (rc.isRedSpecial()) {
							chitsToCheck.add(rc.getGameObject());
						}
					}
				}
			}
			else {
				if (loc == null || loc.clearing == null) return false;
				for (RealmComponent rc : loc.clearing.getClearingComponents()) {
					if (rc.isRedSpecial()) {
						chitsToCheck.add(rc.getGameObject());
					}
				}
			}
		}
		
		if (inventory() || inventoryOnly()) {
			for (GameObject go : character.getInventory()) {
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				if (rc.isRedSpecial()) {
					chitsToCheck.add(go);
				}
			}
		}
		
		boolean foundGate = false;
		String questId = getParentQuest().getGameObject().getStringId();
		Pattern pattern = getChitName().length()==0?null:Pattern.compile(getChitName());
		for (GameObject chit : chitsToCheck) {
			if (!chit.hasThisAttribute(Constants.MISSION) && !chit.hasThisAttribute(Constants.CAMPAIGN) && !chit.hasThisAttribute(Constants.TASK)) continue;
			if (chit.hasThisAttribute(Constants.MISSION) && noMissions()) return false;
			if (chit.hasThisAttribute(Constants.CAMPAIGN) && noCampaigns()) return false;
			if (chit.hasThisAttribute(Constants.TASK) && noTasks()) return false;
			if (requiresMark() && !Quest.GameObjectHasQuestMark(chit, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(chit, questId)) continue;
			if (pattern==null || pattern.matcher(chit.getName()).find()) {
				updateChitMark(chit,questId);
				foundGate = true;
				continue;
			}
		}
		
		return foundGate;
	}
	
	private void updateChitMark(GameObject chit, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(chit, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(chit, questId);
		}
	}
	
	protected String buildDescription() {
		if (currentTile()) {
			return "Character must be in the tile with the "+getChitName();
		}
		return "Character must be in the clearing with the "+getChitName();
	}

	public String getChitName() {
		return getString(CHIT);
	}
	
	public boolean currentTile() {
		return getBoolean(TILE);
	}
	public boolean inventory() {
		return getBoolean(INVENTORY);
	}
	public boolean inventoryOnly() {
		return getBoolean(INVENTORY_ONLY);
	}
	public boolean requiresMark() {
		return getBoolean(REQ_MARK);
	}
	public boolean requiresNoMark() {
		return getBoolean(REQ_NO_MARK);
	}
	public boolean addMark() {
		return getBoolean(ADD_MARK);
	}
	public boolean removeMark() {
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

	public RequirementType getRequirementType() {
		return RequirementType.MissionCampaignLocation;
	}
}