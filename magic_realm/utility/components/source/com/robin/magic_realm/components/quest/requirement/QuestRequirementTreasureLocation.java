package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementTreasureLocation extends QuestRequirement {
	public static final String TREASURE_LOCATION = "_treasure_location";
	public static final String TILE = "_tile";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";
	public static final String DISCOVERY = "_discovery";
	public static final String TWT_ONLY = "_twt_only";
	public static final String NO_TWT = "_no_twt";

	public QuestRequirementTreasureLocation(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> locationsToCheck = new ArrayList<>();
		if (currentTile()) {
			if (loc == null || loc.tile == null) return false;
			for (ClearingDetail cl : loc.tile.getClearings()) {
				for (RealmComponent rc : cl.getDeepClearingComponents()) {
					if (rc.isTreasureLocation()) {
						locationsToCheck.add(rc.getGameObject());
					}
				}
			}
		}
		else {
			if (loc == null || loc.clearing == null) return false;
			for (RealmComponent rc : loc.clearing.getDeepClearingComponents()) {
				if (rc.isTreasureLocation()) {
					locationsToCheck.add(rc.getGameObject());
				}
			}
		}
		
		boolean foundTreasureLocation = false;
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject treasureLocation : locationsToCheck) {
			if (requiresMark() && !Quest.GameObjectHasQuestMark(treasureLocation, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(treasureLocation, questId)) continue;
			if (requiresDiscovery() && !character.hasTreasureLocationDiscovery(treasureLocation.getName())) continue;			
			if (twtOnly() && !treasureLocation.hasThisAttribute(RealmComponent.TREASURE_WITHIN_TREASURE)) continue;
			if (noTwt() && treasureLocation.hasThisAttribute(RealmComponent.TREASURE_WITHIN_TREASURE)) continue;
			if (requiresDiscovery() && !character.hasTreasureLocationDiscovery(treasureLocation.getName())) continue;
			if (getTreasureLocationName()==null || getTreasureLocationName().trim().isEmpty() || treasureLocation.getName().trim().matches(getTreasureLocationName())) {
				updateTreasureLocationMark(treasureLocation,questId);
				foundTreasureLocation = true;
				continue;
			}
		}
		
		return foundTreasureLocation;
	}
	
	private void updateTreasureLocationMark(GameObject gate, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(gate, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(gate, questId);
		}
	}
	
	protected String buildDescription() {
		if (currentTile()) {
			return "Character must be in the tile with the "+getTreasureLocationName();
		}
		return "Character must be in the clearing with the "+getTreasureLocationName();
	}

	public String getTreasureLocationName() {
		return getString(TREASURE_LOCATION);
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
	public boolean requiresDiscovery() {
		return getBoolean(DISCOVERY);
	}
	public boolean twtOnly() {
		return getBoolean(TWT_ONLY);
	}
	public boolean noTwt() {
		return getBoolean(NO_TWT);
	}

	public RequirementType getRequirementType() {
		return RequirementType.TreasureLocation;
	}
}