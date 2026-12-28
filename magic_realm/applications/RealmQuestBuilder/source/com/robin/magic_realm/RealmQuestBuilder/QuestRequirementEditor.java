package com.robin.magic_realm.RealmQuestBuilder;

import java.util.ArrayList;
import java.util.Collections;

import javax.swing.JFrame;

import com.robin.game.objects.*;
import com.robin.magic_realm.RealmQuestBuilder.QuestPropertyBlock.FieldType;
import com.robin.magic_realm.components.*;
import com.robin.magic_realm.components.attribute.ColorMagic;
import com.robin.magic_realm.components.attribute.RelationshipType;
import com.robin.magic_realm.components.quest.*;
import com.robin.magic_realm.components.quest.requirement.*;
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.utility.RealmCalendar;
import com.robin.magic_realm.components.utility.SpellUtility.TeleportType;

public class QuestRequirementEditor extends QuestBlockEditor {

	private Quest quest;
	private QuestRequirement requirement;

	public QuestRequirementEditor(JFrame parent, GameData realmSpeakData, Quest quest, QuestRequirement requirement) {
		super(parent, realmSpeakData, requirement);
		this.quest = quest;
		this.requirement = requirement;
		setLocationRelativeTo(parent);
		read();
	}

	public String getEditorTitle() {
		return "Quest Requirement: " + requirement.getRequirementType();
	}

	public boolean getCanceledEdit() {
		return canceledEdit;
	}

	protected ArrayList<QuestPropertyBlock> createPropertyBlocks() {
		ArrayList<QuestPropertyBlock> list = new ArrayList<>();
		list.add(new QuestPropertyBlock(QuestRequirement.NOT,"NOT",FieldType.Boolean));
		switch (requirement.getRequirementType()) {
			case Action:
				list.add(new QuestPropertyBlock(QuestRequirementAction.ACTION, "Action", FieldType.StringSelector, CharacterActionType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementAction.ACTION_WITHOUT_NATIVES, "Hire and trade action without natives", FieldType.Boolean));
				break;
			case Active:
				break;
			case Attribute:
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.ATTRIBUTE_TYPE, "Which attribute to measure", FieldType.StringSelector, AttributeType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.TARGET_VALUE_TYPE, "Only count points gained during the", FieldType.StringSelector, TargetValueType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.VALUE, "How much should it be", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.REGEX_FILTER, "Filter points to what things (regex)", FieldType.Regex, null, new String[] { "item", "spell", "denizen" }));
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.REGEX_DESCRIPTION, "Optional description for regex", FieldType.TextLine));
				list.add(new QuestPropertyBlock(QuestRequirementAttribute.INCLUDE_INVENTORY, "Do count fame/notoriety of inventory", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirement.AUTO_JOURNAL, "Auto Journal Entry", FieldType.Boolean));
				break;
			case CastMultipleSpells:
				list.add(new QuestPropertyBlock(QuestRequirementCastMultipleSpells.NUMBER_OF_SPELLS, "Number of spells", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementCastMultipleSpells.UNIQUE, "Unique spells", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCastMultipleSpells.TARGET_VALUE_TYPE, "Only count points gained during the", FieldType.StringSelector, TargetValueType.values()));
				break;
			case CastSpell:
				list.add(new QuestPropertyBlock(QuestRequirementCastSpell.REGEX_FILTER, "Spell to be cast (regex)", FieldType.Regex, null, new String[] {"spell"}));
				list.add(new QuestPropertyBlock(QuestRequirementCastSpell.SCROLL_OR_BOOK, "Must use a scroll or book", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCastSpell.ARTIFACT, "Must use an artifact", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCastSpell.RING, "Must use a ring", FieldType.Boolean));
				break;
			case Character:
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.CHARACTER_REGEX, "Name", FieldType.Regex, null, new String[] { "character" }));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.SAME_TILE, "Same tile?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.MARK, "Requires a mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.NO_MARK, "Must have no mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.ADD_MARK, "Add mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.REMOVE_MARK, "Remove mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.GUILD, "Guildmember?", FieldType.StringSelector, getGuildNames()));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.GENDER, "Gender", FieldType.StringSelector, new String[] { QuestConstants.ANY, GenderType.Female.toString(), GenderType.Male.toString() }));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.FIGHTER, "Must be a fighter?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacter.MAGIC_USER, "Must be a magic user?", FieldType.Boolean));
				break;
			case CharacterClass:
				list.add(new QuestPropertyBlock(QuestRequirementCharacterClass.REGEX_FILTER, "Character(s)", FieldType.Regex, null, new String[] {"character"}));
				break;
			case CharacterTrade:
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.DIRECTION, "Direction (quest holder gives/receives)", FieldType.StringSelector, QuestRequirementCharacterTrade.TradeDirection.values()));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.ITEM_REGEX, "Item name (empty = any item)", FieldType.Regex, null, new String[] { "item","treasure" }));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.ITEM_COUNT, "Minimum matching items (0 = no item condition)", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.ITEM_REQ_MARK, "Item  requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.MIN_GOLD, "Minimum gold (0 = no gold condition)", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.PARTNER_REGEX, "Trade partner (empty = any character)", FieldType.Regex, null, new String[] { "character" }));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.PARTNER_REQ_MARK, "Partner requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.PARTNER_REQ_NO_MARK, "Partner requires NO mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.PARTNER_ADD_MARK, "Add mark to partner?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterTrade.PARTNER_REMOVE_MARK, "Remove mark of partner?", FieldType.Boolean));
				break;
			case CharacterType:
				list.add(new QuestPropertyBlock(QuestRequirementCharacterType.REQUIRES_TRANSMORPHED, "Must be transmorphed", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterType.TYPE, "Type", FieldType.StringSelector, TransmorphType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementCharacterType.REGEX_FILTER, "Characters or transmorphed name", FieldType.Regex, null, new String[] {"denizen", "character"}));
				break;
			case Chit:
				list.add(new QuestPropertyBlock(QuestRequirementChit.TYPE, "Chit type", FieldType.StringSelector, QuestRequirementChit.ChitType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementChit.AMOUNT, "Number of chits", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementChit.STRENGTH, "Strength of the chits", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementChit.SPEED, "Speed of the chits (0=any)", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementChit.MAGIC_COLOR, "Magic color (only for magic chits)", FieldType.StringSelector, new Object[] { "Any",ColorMagic.White,ColorMagic.Grey,ColorMagic.Gold,ColorMagic.Purple,ColorMagic.Black }));
				list.add(new QuestPropertyBlock(QuestRequirementChit.MAGIC_TYPE, "Magic type (only for magic chits)", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementChit.ONLY_ACTIVE, "Chits must be active", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementChit.NOT_FATIGUED, "Chits must not be fatigued", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementChit.NOT_WOUNDED, "Chits must not be wounded", FieldType.Boolean));
				break;
			case Clearing:
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE, "Check all clearings of tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE_MARK_REQUIRED, "Tile requires a mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE_NO_MARK_REQUIRED, "Tile must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE_ADD_MARK, "Add mark to tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE_REMOVE_MARK, "Remove mark of tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TILE_SIDE, "Tile side", FieldType.StringSelector, LocationTileSideType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.TYPE, "Clearing type", FieldType.StringSelector, LocationClearingType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_AMOUNT, "Amount of chits in clearing(s)", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_TYPE, "Chit type", FieldType.StringSelector, ChitType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_NAME, "Chit name", FieldType.Regex, null, null));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_MARK_REQUIRED, "Chit requires a mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_NO_MARK_REQUIRED, "Chit must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_ADD_MARK, "Add mark to chit", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementClearing.CHIT_REMOVE_MARK, "Remove mark of chit", FieldType.Boolean));
				break;
			case ColorMagic:
				list.add(new QuestPropertyBlock(QuestRequirementColorMagic.COLOR_KEY, "In the presence of color magic.", FieldType.StringSelector, Constants.MAGIC_COLORS));
				break;
			case Counter:
				list.add(new QuestPropertyBlock(QuestRequirementCounter.COUNTER, "Quest Counter", FieldType.GameObjectWrapperSelector, quest.getCounters().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementCounter.TARGET_VALUE, "Target count", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementCounter.EXCEED_TARGET_VALUE, "Exceed target value allowed", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementCounter.SUBCEED_TARGET_VALUE, "Subceed target value allowed", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirement.AUTO_JOURNAL, "Auto Journal Entry", FieldType.Boolean));
				break;
			case Curse:
				list.add(new QuestPropertyBlock(QuestRequirementCurse.CURSE, "Curse", FieldType.StringSelector, getCurseStrings().toArray()));
				break;
			case Denizens:
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.DENIZEN_REGEX, "Denizen RegEx", FieldType.Regex, null, new String[] { "denizen" }));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.SAME_TILE, "Characters tile only", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.SAME_CLEARING, "Characters clearing only", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.AMOUNT, "Number of denizens", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.VULNERARBILITY, "Vulnerability", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.ATTACK_STRENGTH, "Attack strength", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.ATTACK_SPEED, "Attack speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.ATTACK_LENGTH, "Attack length", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.SHARPNESS, "Number of sharpness stars", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.MOVE_SPEED, "Move speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.FLY_SPEED, "Fly speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.MISSILE, "Must own missile attack", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.ARMORED, "Must be armored", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.CHECK_BOTH_SIDES, "Check ligth and dark chit sides", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.INCLUDE_WEAPONS, "Include monster weapons", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.REQ_MARK, "Requires a mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.REQ_NO_MARK, "Must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.NATIVES_ONLY, "Only Natives", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.MONSTERS_ONLY, "Only Monsters", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.GUARDIANS_ONLY, "Only Guardians", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.IGNORE_HIRELINGS, "Ignore hirelings", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.IGNORE_CONTROLLED_DENIZENS, "Ignore controlled denizens", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.IGNORE_COMPANIONS, "Ignore companions", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDenizens.IGNORE_SUMMONED, "Ignore summoned", FieldType.Boolean));
				break;
			case Discovery:
				list.add(new QuestPropertyBlock(QuestRequirementDiscovery.DISCOVERY_KEY, "Discovery", FieldType.StringSelector, getDiscoveryStrings().toArray()));
				break;
			case DiscoveryPathsPassagesOfLocation:
				list.add(new QuestPropertyBlock(QuestRequirementDiscoveryPathsPassagesOfLocation.LOCATION, "Quest Location", FieldType.GameObjectWrapperSelector, quest.getLocations().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementDiscoveryPathsPassagesOfLocation.PATHS, "Hidden Paths", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDiscoveryPathsPassagesOfLocation.PASSAGES, "Secret Passages", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDiscoveryPathsPassagesOfLocation.TILE_SIDES, "Tile sides", FieldType.StringSelector, QuestRequirementDiscoveryPathsPassagesOfLocation.TileSides.values()));
				break;
			case DwellingLocation:
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.DWELLING, "Dwelling", FieldType.Regex, null, new String[] { RealmComponent.DWELLING+",!virtual_dwelling" }));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.TILE, "Check in whole tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.REQ_MARK, "Dwelling requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.REQ_NO_MARK, "Dwelling must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.ADD_MARK, "Add mark to Dwelling", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.REMOVE_MARK, "Remove mark from Dwelling", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.GENERAL_DWELLINGS_ONLY, "Only general dwellings", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementDwellingLocation.NON_GENERAL_DWELLINGS_ONLY, "No general dwellings", FieldType.Boolean));
				break;
			case Enchant:
				list.add(new QuestPropertyBlock(QuestRequirementEnchant.TYPE, "Target", FieldType.StringSelector, new String[] { "chit", RealmComponent.TILE} ));
				list.add(new QuestPropertyBlock(QuestRequirementEnchant.CHIT, "Enchanted chit / chit must be on the tile", FieldType.StringSelector, getAllChitTypes() ));
				list.add(new QuestPropertyBlock(QuestRequirementEnchant.SITE, "Site ust be on the tile?", FieldType.StringSelector, getTreasureLocationsAndRedSpecialsAndDwellingsStrings().toArray()));
				break;
			case Fighter:
				break;
			case Fly:
				list.add(new QuestPropertyBlock(QuestRequirementFly.FLY, "Needs to fly?", FieldType.StringSelector, new String[] { QuestRequirementFly.FLYING,QuestRequirementFly.ABILITY_TO_FLY }));
				break;
			case FoundHiddenEnemies:
				break;
			case GameEnd:
				break;
			case GamePhase:
				list.add(new QuestPropertyBlock(QuestRequirementGamePhase.GAME_PHASE_TYPE, "Only at", FieldType.StringSelector, GamePhaseType.values()));
				break;
			case GateLocation:
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.GATE, "Gate", FieldType.Regex, null, new String[] { RealmComponent.GATE }));
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.TILE, "Check in whole tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.REQ_MARK, "Gate requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.REQ_NO_MARK, "Gate must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.ADD_MARK, "Add mark to Gate", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGateLocation.REMOVE_MARK, "Remove mark from Gate", FieldType.Boolean));
				break;
			case Gender:
				list.add(new QuestPropertyBlock(QuestRequirementGender.GENDER, "Gender", FieldType.StringSelector, new String[] { GenderType.Female.toString(), GenderType.Male.toString() }));
				break;
			case Guild:
				list.add(new QuestPropertyBlock(QuestRequirementGuild.GUILD, "Guild", FieldType.Regex, null, new String[] { RealmComponent.GUILD }));
				list.add(new QuestPropertyBlock(QuestRequirementGuild.GUILD_LEVEL, "Guild level (1-3)", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementGuild.EXCEED_LEVEL, "Exceed target level allowed", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuild.SUBCEED_LEVEL, "Subceed target level allowed", FieldType.Boolean));
				break;
			case GuildLocation:
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.GUILD, "Guild", FieldType.Regex, null, new String[] { RealmComponent.GUILD }));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.CURRENT_GUILD, "Check for current Guild", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.TILE, "Check in whole tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.REQ_MARK, "Guild requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.REQ_NO_MARK, "Guild must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.ADD_MARK, "Add mark to Guild", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementGuildLocation.REMOVE_MARK, "Remove mark from Guild", FieldType.Boolean));
				break;
			case Hidden:
				break;
			case HideResult:
				list.add(new QuestPropertyBlock(QuestRequirementHideResult.DIE_ROLL, "Die roll", FieldType.StringSelector, DieRollType.values()));
				break;
			case Hire:
				list.add(new QuestPropertyBlock(QuestRequirementHire.REGEX_FILTER, "Denizen", FieldType.Regex, null, new String[] { "denizen" }));
				list.add(new QuestPropertyBlock(QuestRequirementHire.NUMBER_OF_HIRELINGS, "Number of hirelings", FieldType.Number));
				break;
			case Hirelings:
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.HIRELING_REGEX, "Hireling RegEx", FieldType.Regex, null, new String[] { "denizen" }));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.AMOUNT, "Number of hirelings", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.REQUIRES_MARK, "Requires a mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.REQUIRES_NO_MARK, "Must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.MUST_FOLLOW, "Must be following", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.SAME_LOCATION, "Same location (incl. character riding it)", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.VULNERARBILITY, "Vulnerability", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.ATTACK_STRENGTH, "Attack strength", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.ATTACK_SPEED, "Attack speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.ATTACK_LENGTH, "Attack length", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.SHARPNESS, "Number of sharpness stars", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.MOVE_SPEED, "Move speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.FLY_SPEED, "Fly speed", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.MISSILE, "Must own missile attack", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.ARMORED, "Must be armored", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.CHECK_BOTH_SIDES, "Check ligth and dark chit sides", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementHirelings.INCLUDE_WEAPONS, "Include monster weapons", FieldType.Boolean));
				break;
			case Inventory:
				list.add(new QuestPropertyBlock(QuestRequirementLoot.TREASURE_TYPE, "Type of inventory", FieldType.StringSelector, TreasureType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REGEX_FILTER, "Inventory name filter (regex)", FieldType.Regex, null, new String[] { "item","treasure_within_treasure" }));
				list.add(new QuestPropertyBlock(QuestRequirementInventory.NUMBER, "How many in inventory?", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementInventory.EXACT_NUMBER, "Exactly the amount?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementInventory.ITEM_ACTIVE, "Require activated?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementInventory.ITEM_DEACTIVE, "Require deactivated?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_MARK, "Requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_NO_MARK, "Must have no mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.ADD_MARK, "Add marks to items?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REMOVE_MARK, "Remove marks from items?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_ABILITY, "Requires ability?", FieldType.TextLine));
				break;
			case InventoryValue:
				list.add(new QuestPropertyBlock(QuestRequirementInventoryValue.GOLD_VALUE, "Value of Gold", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementInventoryValue.FAME_VALUE, "Value of Fame", FieldType.NumberAll));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.TREASURE_TYPE, "Type of inventory", FieldType.StringSelector, TreasureType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REGEX_FILTER, "Inventory name filter (regex)", FieldType.Regex, null, new String[] { "item","treasure_within_treasure" }));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_MARK, "Requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_NO_MARK, "Must have no mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_ABILITY, "Requires ability?", FieldType.TextLine));
				break;
			case Kill:
				list.add(new QuestPropertyBlock(QuestRequirementKill.REGEX_FILTER, "Denizen name filter (regex)", FieldType.Regex, null, new String[] { "denizen" }));
				list.add(new QuestPropertyBlock(QuestRequirementKill.REGEX_DESCRIPTION, "Optional description for regex", FieldType.TextLine));
				list.add(new QuestPropertyBlock(QuestRequirementKill.VALUE, "How many (" + QuestConstants.ALL_VALUE + " means ALL)", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementKill.VULNERABILITY, "Vulnerability", FieldType.StringSelector, VulnerabilityType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementKill.ARMORED, "Armor", FieldType.StringSelector, ArmoredType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementKill.TARGET_VALUE_TYPE, "Only count points gained during the", FieldType.StringSelector, TargetValueType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementKill.REQUIRE_MARK, "Mark is required", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementKill.REQUIRE_NO_MARK, "Must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementKill.KILL_CHARACTERS, "Must kill characters (not denizens)", FieldType.Boolean));
				break;
			case KillDenizenSummonedByChit:
				list.add(new QuestPropertyBlock(QuestRequirementKillDenizenSummonedByChit.CHIT, "Chit type", FieldType.StringSelector, getAllChitTypes()));
				list.add(new QuestPropertyBlock(QuestRequirementKillDenizenSummonedByChit.TILE_TYPE, "Tile type", FieldType.StringSelector, getAllTileTypes()));
				list.add(new QuestPropertyBlock(QuestRequirementKillDenizenSummonedByChit.SAME_CLEARING, "Must be in the clearing with the chit", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementKillDenizenSummonedByChit.REQUIRE_MARK, "Mark is required", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementKillDenizenSummonedByChit.REQUIRE_NO_MARK, "Must have no mark", FieldType.Boolean));
				break;
			case KillGuardian:
				list.add(new QuestPropertyBlock(QuestRequirementKillGuardian.GUARDIAN_AND_SITE, "Guardian", FieldType.StringSelector, getGuardians().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementKillGuardian.TARGET_VALUE_TYPE, "Only count points gained during the", FieldType.StringSelector, TargetValueType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementKillGuardian.REQUIRE_MARK, "Mark is required", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementKillGuardian.REQUIRE_NO_MARK, "Must have no mark", FieldType.Boolean));
				break;
			case LearnAwaken:
				list.add(new QuestPropertyBlock(QuestRequirementLearnAwaken.REGEX_FILTER, "Spell filter (regex)", FieldType.Regex, null, new String[] { "spell,learnable" }));
				list.add(new QuestPropertyBlock(QuestRequirementLearnAwaken.MUST_LEARN, "Must Learn Spell", FieldType.Boolean));
				break;
			case LocationExists:
				list.add(new QuestPropertyBlock(QuestRequirementLocationExists.LOCATION, "Quest Location", FieldType.GameObjectWrapperSelector, quest.getLocations().toArray()));
				break;	
			case Loot:
				list.add(new QuestPropertyBlock(QuestRequirementLoot.TREASURE_TYPE, "Type of Loot to acquire", FieldType.StringSelector, TreasureType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REGEX_FILTER, "Loot name filter (regex)", FieldType.Regex, null, new String[] { "item","treasure_within_treasure" }));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_MARK, "Loot requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_NO_MARK, "Loot must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.ADD_MARK, "Add marks to loot?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REMOVE_MARK, "Remove marks from loot?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementLoot.REQ_ABILITY, "Requires ability?", FieldType.TextLine));
				break;
			case NextPhase:
				list.add(new QuestPropertyBlock(QuestRequirementNextPhase.PHASES_TO_SKIP, "Phases to pass (1 day has 4 phases)", FieldType.Number));
				break;
			case NoDenizens:
				list.add(new QuestPropertyBlock(QuestRequirementNoDenizens.NO_MONSTERS, "No Monsters", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementNoDenizens.NO_NATIVES, "No Natives", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementNoDenizens.TILE_WIDE, "All Tile Clearings", FieldType.Boolean));
				break;
			case MagicUser:
				break;
			case MapChit:
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.CHIT, "Chit name", FieldType.Regex, null, new String[] { "chit,sound|warning" }));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.SOUND, "Check for sound chits", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.WARNING, "Check for warning chits", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.REQ_MARK, "Chit requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.REQ_NO_MARK, "Chit must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.ADD_MARK, "Add mark to Chit", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMapChit.REMOVE_MARK, "Remove mark from Chit", FieldType.Boolean));
				break;
			case MinorCharacter:
				list.add(new QuestPropertyBlock(QuestRequirementMinorCharacter.MINOR_CHARACTER, "Minor character ", FieldType.SmartTextLine, quest.getMinorCharacters().toArray()));
				break;
			case MissionCampaign:
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.ACTION_TYPE, "Mission/Campaign action", FieldType.StringSelector, CharacterActionType.mcValues()));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.DISABLE_ON_PICKUP, "Disable on Pickup", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.REGEX_FILTER, "Mission/Campaign filter (regex)", FieldType.Regex, null, new String[] { "mission","campaign","task" }));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.REQUIRES_MARK, "Requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.REQUIRES_NO_MARK, "Must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.ADD_MARK, "Add mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.REMOVE_MARK, "Remove mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.NO_MISSIONS, "Do not check for missions", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.NO_CAMPAIGNS, "Do not check for campaigns", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaign.NO_TASKS, "Do not check for tasks", FieldType.Boolean));
				break;
			case MissionCampaignLocation:
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.CHIT, "Chit", FieldType.Regex, null, new String[] { "mission","campaign","task" }));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.TILE, "Check in whole tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.REQ_MARK, "Chit requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.REQ_NO_MARK, "Chit must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.ADD_MARK, "Add mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.REMOVE_MARK, "Remove mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.INVENTORY, "Check chits in inventory too", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.INVENTORY_ONLY, "Check ONLY chits in inventory", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.NO_MISSIONS, "Do not check for missions", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.NO_CAMPAIGNS, "Do not check for campaigns", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementMissionCampaignLocation.NO_TASKS, "Do not check for tasks", FieldType.Boolean));
				break;
			case OccupyLocation:
				list.add(new QuestPropertyBlock(QuestRequirementLocation.LOCATION, "Quest Location", FieldType.GameObjectWrapperSelector, quest.getLocations().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementLocation.NON_CLEARING, "Non-clearing location allowed", FieldType.Boolean));
				break;
			case Open:
				list.add(new QuestPropertyBlock(QuestRequirementOpen.LOCATION_REGEX, "Location to open/search", FieldType.Regex, null, new String[] { "needs_open", "search" }));
				list.add(new QuestPropertyBlock(QuestRequirementOpen.OPEN_BY_ANYONE, "Open by anyone (chest or vault)", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementOpen.ADD_MARK, "Add mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementOpen.REMOVE_MARK, "Remove mark", FieldType.Boolean));
				break;
			case Path:
				list.add(new QuestPropertyBlock(QuestRequirementPath.PATH, "Specific Path (like \"CV1 CV3 CV6 CV4 CV5\")", FieldType.SmartTextArea, getAllClearingCodes()));
				list.add(new QuestPropertyBlock(QuestRequirementPath.TIME_RESTRICTION, "Only count moves made during the", FieldType.StringSelector, TargetValueType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementPath.CHECK_REVERSE, "Either direction", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementPath.ALLOW_TRANSPORT, "Allow teleport", FieldType.Boolean));
				break;
			case Probability:
				list.add(new QuestPropertyBlock(QuestRequirementProbability.CHANCE, "Probability in % (1-100)", FieldType.Number));
				list.add(new QuestPropertyBlock(QuestRequirementProbability.MAX_NUMBER_OF_CHECKS, "Max. checks per day (0: unlimited)", FieldType.NumberAll));
				break;
			case Relationship:
				list.add(new QuestPropertyBlock(QuestRequirementRelationship.NATIVE_GROUP, "Native group", FieldType.Regex, null, new String[] {"native,rank=HQ", "visitor"}));
				list.add(new QuestPropertyBlock(QuestRequirementRelationship.RELATIONSHIP_LEVEL, "Relationship", FieldType.StringSelector, RelationshipType.RelationshipNames));
				list.add(new QuestPropertyBlock(QuestRequirementRelationship.EXCEED_LEVEL, "Exceed target level allowed", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementRelationship.SUBCEED_LEVEL, "Subceed target level allowed", FieldType.Boolean));
				break;
			case SearchResult:
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.REQ_TABLENAME, "Search table", FieldType.StringSelector, SearchTableType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.LOCATION, "Location of search", FieldType.GameObjectWrapperSelector, getOptionalQuestLocationArray().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.TARGET_LOC, "Target of search", FieldType.GameObjectWrapperSelector, getOptionalQuestLocationArray().toArray()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.TARGET_REGEX, "OR", FieldType.Regex, null, new String[] { "rank|ts_section,commerce|ts_section,!dwelling,!summon,!guild" }));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.RESULT1, "Search result", FieldType.StringSelector, SearchResultType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.RESULT2, "OR", FieldType.StringSelector, SearchResultType.optionalValues()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.RESULT3, "OR", FieldType.StringSelector, SearchResultType.optionalValues()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.REQUIRES_GAIN, "Requires search effect", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementSearchResult.REQUIRES_NO_GAIN, "Requires no search effect", FieldType.Boolean));
				break;
			case SearchTile:
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.TILE_TYPE, "Tile type", FieldType.StringSelector, getAllTileTypes()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.CHIT, "Chit", FieldType.StringSelector, getAllChitTypes()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.HIGHEST_NUMBERED_CLREAING, "Highest numbered clearing with site/sound", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.TABLENAME, "Search table", FieldType.StringSelector, SearchTableType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.RESULT1, "Search result", FieldType.StringSelector, SearchResultType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.RESULT2, "OR", FieldType.StringSelector, SearchResultType.optionalValues()));
				list.add(new QuestPropertyBlock(QuestRequirementSearchTile.RESULT3, "OR", FieldType.StringSelector, SearchResultType.optionalValues()));
				break;
			case Season:
				list.add(new QuestPropertyBlock(QuestRequirementSeason.SEASON, "Season", FieldType.StringSelector, getSeasonStrings().toArray() ));
				break;
			case Stealing:
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM, "Victim", FieldType.StringSelector, QuestRequirementStealing.VictimType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_REGEX, "Victim Regex", FieldType.Regex, null, new String[] { "native,rank=HQ","character" }));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_REQ_MARK, "Victim requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_REQ_NO_MARK, "Victim must have no mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_ADD_MARK, "Victim add mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_REMOVE_MARK, "Victim remove mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_GUILD, "Targeted character is a guildmember?", FieldType.StringSelector, getGuildNames()));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_GENDER, "Targeted character's gender", FieldType.StringSelector, new String[] { QuestConstants.ANY, GenderType.Female.toString(), GenderType.Male.toString() }));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_FIGHTER, "Targeted character must be a fighter?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.VICTIM_MAGIC_USER, "Targeted character must be a magic user?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.ITEM_TYPE, "Item type", FieldType.StringSelector, QuestRequirementStealing.ItemType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.ITEM_REQ_MARK, "Item requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.ITEM_REQ_NO_MARK, "Item must have no mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.ITEM_ADD_MARK, "Item add mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementStealing.ITEM_REMOVE_MARK, "Item remove mark?", FieldType.Boolean));
				break;
			case TimePassed:
				list.add(new QuestPropertyBlock(QuestRequirementTimePassed.VALUE, "How many days", FieldType.Number));
				break;
			case Trade:
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_TYPE, "Buy or Sell", FieldType.StringSelector,  TradeType.values()));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_ITEM_REGEX, "Item Traded", FieldType.Regex, null, new String[] { "item" }));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_WITH_REGEX, "Trade With", FieldType.Regex, null, new String[] { "native,rank=HQ","visitor" }));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_ITEM, "Item?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_TREASURE, "Treasure?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_SPELL, "Spell?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.TRADE_CONDITIONAL_FAME, "Trade item with conditional fame?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.REQ_MARK, "Traded item requires mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.REQ_NO_MARK, "Traded item requires NO mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.ADD_MARK, "Add mark to traded item?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTrade.REMOVE_MARK, "Remove mark of traded item?", FieldType.Boolean));
				break;
			case Traveler:
				list.add(new QuestPropertyBlock(QuestRequirementTraveler.TRAVELER_REGEX, "Name", FieldType.Regex, null, new String[] { Constants.TRAVELER_TEMPLATE }));
				list.add(new QuestPropertyBlock(QuestRequirementTraveler.SAME_TILE, "Same tile?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTraveler.MARK, "Requires a mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTraveler.NO_MARK, "Must have no mark?", FieldType.Boolean));
				break;
			case Treachery:
				list.add(new QuestPropertyBlock(QuestRequirementTreachery.REGEX_FILTER, "Denizen", FieldType.Regex, null, new String[] {"denizen"}));
				list.add(new QuestPropertyBlock(QuestRequirementTreachery.NATIVE_ONLY, "Only natives?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreachery.KILL_IN_COMBAT, "Kill betrayed denizen in same combat?", FieldType.Boolean));
				break;
			case TreasureLocation:
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.TREASURE_LOCATION, "Treasure Location", FieldType.Regex, null, new String[] { RealmComponent.TREASURE_LOCATION+",!"+RealmComponent.TREASURE_WITHIN_TREASURE+",!"+RealmComponent.TREASURE }));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.TILE, "Check in whole tile", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.REQ_MARK, "Treasure Location requires mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.REQ_NO_MARK, "Treasure Location must have no mark", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.ADD_MARK, "Add mark to Treasure Location", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.REMOVE_MARK, "Remove mark from Treasure Location", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementTreasureLocation.DISCOVERY, "Needs discovery", FieldType.Boolean));
				break;
			case Teleport:
				list.add(new QuestPropertyBlock(QuestRequirementTeleport.TELEPORT_TYPE, "Teleport type", FieldType.StringSelector, getTeleportTypes().toArray()));
				break;
			case Visitor:
				list.add(new QuestPropertyBlock(QuestRequirementVisitor.VISITOR_REGEX, "Name", FieldType.Regex, null, new String[] { Constants.VISITOR }));
				list.add(new QuestPropertyBlock(QuestRequirementVisitor.SAME_TILE, "Same tile?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementVisitor.MARK, "Requires a mark?", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementVisitor.NO_MARK, "Must have no mark?", FieldType.Boolean));
				break;
			case Weather:
				list.add(new QuestPropertyBlock(QuestRequirementWeather.WEATHER_ENABLED, "Weather must be enabled", FieldType.Boolean));
				list.add(new QuestPropertyBlock(QuestRequirementWeather.WEATHER, "Weather", FieldType.StringSelector, new String[] {"", RealmCalendar.WEATHER_CLEAR, RealmCalendar.WEATHER_SHOWERS, RealmCalendar.WEATHER_STORM, RealmCalendar.WEATHER_SPECIAL}));
				break;
		}
		return list;
	}

	private String[] getAllClearingCodes() {
		ArrayList<String> list = new ArrayList<>();
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("tile")) {
			TileComponent tile = (TileComponent)RealmComponent.getRealmComponent(go);
			String code = tile.getTileCode();
			for (ClearingDetail clearing:tile.getClearings()) {
				list.add(code+clearing.getNumString());
			}
		}
		Collections.sort(list);
		return list.toArray(new String[list.size()]);
	}
	
	private String[] getAllTileTypes() {
		ArrayList<String> list = new ArrayList<>();
		ArrayList<String> choices = new ArrayList<>();
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("tile")) {
			TileComponent tile = (TileComponent)RealmComponent.getRealmComponent(go);
			String type = tile.getTileType();
			if (!list.contains(type)) {
				list.add(type);
			}
		}
		Collections.sort(list);
		
		choices.add(QuestConstants.ANY);
		choices.addAll(list);
		
		return choices.toArray(new String[list.size()]);
	}
	
	private String[] getAllChitTypes() {
		ArrayList<String> list = new ArrayList<>();
		ArrayList<String> choices = new ArrayList<>();
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("chit,!red_special,!treasure_location,!minor_tl,!traveler,!gold,!guild,!gate")) {
			if (!list.contains(go.getName())) {
				list.add(go.getName());
			}
			RealmComponent rc = RealmComponent.getRealmComponent(go);
			if (rc.isSound()) {
				String sound = go.getThisAttribute(RealmComponent.SOUND);
				if (!list.contains(sound.toString())) {
					list.add(sound);
				}
			}
			if (rc.isWarning()) {
				String warning = go.getThisAttribute(RealmComponent.WARNING);
				if (!list.contains(warning.toString())) {
					list.add(warning);
				}
			}
		}
		Collections.sort(list);
		
		choices.add(QuestConstants.NONE);
		choices.addAll(list);
		
		return choices.toArray(new String[list.size()]);
	}
	
	private static ArrayList<String> getCurseStrings() {
		ArrayList<String> list = new ArrayList<>();
		list.add(Constants.ASHES);
		list.add(Constants.DISGUST);
		list.add(Constants.EYEMIST);
		list.add(Constants.ILL_HEALTH);
		list.add(Constants.SQUEAK);
		list.add(Constants.WITHER);
		list.add(Constants.MESMERIZE);
		return list;
	}
	
	private ArrayList<String> getDiscoveryStrings() {
		ArrayList<String> list = new ArrayList<>();
		
		// Build the discovery lists
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("treasure_location,discovery")) {
			if(!list.contains(go.getName())) list.add(go.getName());
		}
		for(GameObject go:pool.find("red_special")) {
			if(!list.contains(go.getName())) list.add(go.getName());
		}
		Collections.sort(list);
		
		ArrayList<String> sublist = new ArrayList<>();
		for(GameObject go:pool.find("tile")) {
			TileComponent tile = (TileComponent)RealmComponent.getRealmComponent(go);
			for(PathDetail path:tile.getHiddenPaths()) {
				if(!sublist.contains(path.getFullPathKey())) sublist.add(path.getFullPathKey());
			}
			for(PathDetail path:tile.getSecretPassages()) {
				if(!sublist.contains(path.getFullPathKey())) sublist.add(path.getFullPathKey());
			}
		}
		Collections.sort(sublist);
		list.addAll(sublist);
		
		sublist = new ArrayList<>();
		for(GameObject go:pool.find(Constants.GUILD)) {
			if(!sublist.contains(go.getName())) sublist.add(go.getName());
		}
		Collections.sort(sublist);
		list.addAll(sublist);
		
		return list;
	}
	
	private ArrayList<String> getTreasureLocationsAndRedSpecialsAndDwellingsStrings() {
		ArrayList<String> list = new ArrayList<>();
		ArrayList<String> choices = new ArrayList<>();
		
		// Build the discovery lists
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("treasure_location")) {
			if(!list.contains(go.getName())) list.add(go.getName());
		}
		for(GameObject go:pool.find("red_special")) {
			if(!list.contains(go.getName())) list.add(go.getName());
		}
		for(GameObject go:pool.find("dwelling,!virtual_dwelling")) {
			if(!list.contains(go.getName())) list.add(go.getName());
		}
		Collections.sort(list);
		
		choices.add(QuestConstants.NONE);
		choices.addAll(list);
		
		return choices;
	}

	private ArrayList<QuestLocation> getOptionalQuestLocationArray() {
		ArrayList<QuestLocation> list = new ArrayList<>();
		ArrayList<QuestLocation> locations = quest.getLocations();
		if (locations != null) {
			list.addAll(locations);
		}
		list.add(0, null);
		return list;
	}
	
	private ArrayList<String> getSeasonStrings() {
		ArrayList<String> list = new ArrayList<>();
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		for(GameObject go:pool.find("season")) {
			list.add(go.getName());
		}
		Collections.sort(list);		
		return list;
	}
	
	private ArrayList<String> getGuardians() {
		ArrayList<String> guardians = new ArrayList<String>();
		GamePool pool = new GamePool(realmSpeakData.getGameObjects());
		ArrayList<GameObject> monsters = pool.find("monster,setup_start");
		for (GameObject monster : monsters) {
			String setupStart = monster.getThisAttribute("setup_start");
			if (setupStart!=null && !setupStart.isEmpty()) {
				ArrayList<GameObject> boxes = pool.find("name="+setupStart+",treasure_location");
				for (GameObject box : boxes) {
					String guardianAndSite = monster.getName()+" ("+box.getName()+")";
					if (!guardians.contains(guardianAndSite)) {
						guardians.add(guardianAndSite);
					}
				}
			}
		}
		Collections.sort(guardians);
		return guardians;
	}
	
	private static ArrayList<String> getTeleportTypes() {
		ArrayList<String> list = new ArrayList<>();
		ArrayList<String> teleportTypes = new ArrayList<String>();
		for (TeleportType type : TeleportType.values()) {
			list.add(type.toString());
		}
		teleportTypes.add(QuestRequirementTeleport.ANY_TYPE);
		Collections.sort(list);
		teleportTypes.addAll(list);
		return teleportTypes;
	}
}