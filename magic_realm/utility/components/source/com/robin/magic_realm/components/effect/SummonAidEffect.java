package com.robin.magic_realm.components.effect;

import java.util.ArrayList;
import java.util.Optional;
import java.util.function.Predicate;

import javax.swing.JOptionPane;

import com.robin.game.objects.GameObject;
import com.robin.general.util.Extensions;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.RelationshipType;
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.utility.SetupCardUtility;
import com.robin.magic_realm.components.utility.SpellUtility;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class SummonAidEffect implements ISpellEffect {

	@Override
	public void apply(SpellEffectContext context) {
		CharacterWrapper character = context.getCharacterTarget();
		
		//This spell requires 1 gold as a "sacrifice"
		if(character.getGold() < 1){
			JOptionPane.showMessageDialog(context.Parent, "Summon Aid failed: requires 1 gold to cast.", "Summon Aid", JOptionPane.WARNING_MESSAGE);
			context.Spell.expireSpell();
			return;
		}
		
		character.setGold(character.getGold() - 1);

		//find all possible groups to summon from
		ArrayList<String>friends = character.getRelationshipList(Constants.GAME_RELATIONSHIP, RelationshipType.FRIENDLY);
		ArrayList<String>allies = character.getRelationshipList(Constants.GAME_RELATIONSHIP, RelationshipType.ALLY);
		Predicate<GameObject> available = go -> {
				CharacterWrapper cw = new CharacterWrapper(go);
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				return !cw.isDead() && rc.getOwnerId() == null;
		};
		
		//find a guy to summon
		Optional<GameObject>buddy = Extensions.coalesce(
				SpellUtility.findNativeFromTheseGroups(allies, available, context.Game),
				SpellUtility.findNativeFromTheseGroups(friends, available, context.Game));
		
		if(!buddy.isPresent()){
			JOptionPane.showMessageDialog(context.Parent, "Summon Aid failed: no available friendly or allied natives to summon.", "Summon Aid", JOptionPane.WARNING_MESSAGE);
			context.Spell.cancelSpell();
			return;
		}
		
		context.Spell.getGameObject().setThisAttribute("SummonedNative", buddy.get().getStringId());
		
		//bring the summon to you
		SpellUtility.bringSummonToClearing(character, buddy.get(), context.Spell, null);
	}

	@Override
	public void unapply(SpellEffectContext context) {
		String summonedIdStr = context.Spell.getGameObject().getThisAttribute("SummonedNative");
		if (summonedIdStr == null) return; // spell expired/cancelled before a native was summoned
		long id = Long.parseLong(summonedIdStr);
		
		GameObject buddy = context.getGameData().getGameObjects().stream()
							.filter(go -> go.equalsId(id))
							.findFirst()
							.get();
		
		String nativeGroup = buddy.getThisAttribute("native");
		
		CharacterWrapper cw = new CharacterWrapper(buddy);
		CharacterWrapper casterCharacter = new CharacterWrapper(context.Caster);
		
		if(cw.isDead()){
			casterCharacter.changeRelationship(Constants.GAME_RELATIONSHIP, nativeGroup, -1, false);
		}
		else {
			casterCharacter.removeHireling(buddy);
			SetupCardUtility.resetDenizen(buddy);
		}
	}

}
