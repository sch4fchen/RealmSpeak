package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementGuildLocation extends QuestRequirement {
	public static final String GUILD = "_guild";
	public static final String CURRENT_GUILD = "_current_guild";
	public static final String TILE = "_tile";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";

	public QuestRequirementGuildLocation(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> guildsToCheck = new ArrayList<>();
		if (currentTile()) {
			if (loc == null || loc.tile == null) return false;
			for (ClearingDetail cl : loc.tile.getClearings()) {
				RealmComponent guild = cl.getGuild();
				if (guild != null) {
					guildsToCheck.add(guild.getGameObject());
				}
			}
		}
		else {
			if (loc == null || loc.clearing == null || loc.clearing.getGuild() == null) return false;
			guildsToCheck.add(loc.clearing.getGuild().getGameObject());
		}
		
		boolean foundGuild = false;
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject guild : guildsToCheck) {
			if (requiresMark() && !Quest.GameObjectHasQuestMark(guild, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(guild, questId)) continue;
			if (currentGuildLocation() && character.getCurrentGuild()!=null && guild.getName().matches(character.getCurrentGuild())) {
				updateGuildMark(guild,questId);
				foundGuild = true;
				continue;
			}
			if (!currentGuildLocation() && guild.getName().matches(getGuildName())) {
				updateGuildMark(guild,questId);
				foundGuild = true;
				continue;
			}
		}
		
		return foundGuild;
	}
	
	private void updateGuildMark(GameObject guild, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(guild, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(guild, questId);
		}
	}
	
	protected String buildDescription() {
		if (currentGuildLocation()) {
			if (currentTile()) {
				return "Character must be in the tile with his current Guild.";
			}
			return "Character must be in the clearing with his current Guild.";
		}
		if (currentTile()) {
			return "Character must be in the tile with the "+getGuildName();
		}
		return "Character must be in the clearing with the "+getGuildName();
	}

	public String getGuildName() {
		return getString(GUILD);
	}
	
	public boolean currentGuildLocation() {
		return getBoolean(CURRENT_GUILD);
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

	public RequirementType getRequirementType() {
		return RequirementType.GuildLocation;
	}
}