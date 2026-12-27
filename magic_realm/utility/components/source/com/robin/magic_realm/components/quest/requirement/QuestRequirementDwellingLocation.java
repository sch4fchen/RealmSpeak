package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementDwellingLocation extends QuestRequirement {
	public static final String DWELLING = "_dwelling";
	public static final String TILE = "_tile";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";
	public static final String GENERAL_DWELLINGS_ONLY = "_general_dwellings";
	public static final String NON_GENERAL_DWELLINGS_ONLY = "_non_general_dwellings";

	public QuestRequirementDwellingLocation(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> dwellingsToCheck = new ArrayList<>();
		if (currentTile()) {
			if (loc == null || loc.tile == null) return false;
			for (ClearingDetail cl : loc.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isDwelling()) {
						if (generalDwellingsOnly() && !rc.isGeneralDwelling()) continue;
						if (nonGeneralDwellingsOnly() && rc.isGeneralDwelling()) continue;
						dwellingsToCheck.add(rc.getGameObject());
					}
				}
			}
		}
		else {
			if (loc == null || loc.clearing == null) return false;
			for (RealmComponent rc : loc.clearing.getClearingComponents()) {
				if (rc.isDwelling()) {
					if (generalDwellingsOnly() && !rc.isGeneralDwelling()) continue;
					if (nonGeneralDwellingsOnly() && rc.isGeneralDwelling()) continue;
					dwellingsToCheck.add(rc.getGameObject());
				}
			}
		}
		
		boolean foundDwelling = false;
		String questId = getParentQuest().getGameObject().getStringId();
		Pattern pattern = getDwellingName().length()==0?null:Pattern.compile(getDwellingName());
		for (GameObject dwelling : dwellingsToCheck) {
			if (requiresMark() && !Quest.GameObjectHasQuestMark(dwelling, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(dwelling, questId)) continue;
			if (pattern==null || pattern.matcher(dwelling.getName()).find()) {
				updateDwellingMark(dwelling,questId);
				foundDwelling = true;
				continue;
			}
		}
		
		return foundDwelling;
	}
	
	private void updateDwellingMark(GameObject gate, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(gate, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(gate, questId);
		}
	}
	
	protected String buildDescription() {
		if (currentTile()) {
			return "Character must be in the tile with the "+getDwellingName();
		}
		return "Character must be in the clearing with the "+getDwellingName();
	}

	public String getDwellingName() {
		return getString(DWELLING);
	}
	
	public boolean currentTile() {
		return getBoolean(TILE);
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
	public boolean generalDwellingsOnly() {
		return getBoolean(GENERAL_DWELLINGS_ONLY);
	}
	public boolean nonGeneralDwellingsOnly() {
		return getBoolean(NON_GENERAL_DWELLINGS_ONLY);
	}

	public RequirementType getRequirementType() {
		return RequirementType.DwellingLocation;
	}
}