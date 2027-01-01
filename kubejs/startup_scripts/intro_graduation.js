// FTB Quests shares task credit. Veto ineligible personal claims before FTB
// consumes them. A choice packet calls tryClaim on the selected child reward.
const TmmClaimPre = Java.loadClass('dev.ftb.mods.ftbquests.events.ClaimRewardEvent$Pre')
const TmmClaimResult = Java.loadClass('dev.architectury.event.EventResult')
const TmmNewbie = Java.loadClass('io.github.heatwaveqc.tyr.progression.runtime.NewbieMode')

function tmmIntroClaim(reward, player) {
  const id = String(reward.getCodeString())
  // Hard Mode is readable from arrival. Neither the shared check nor a
  // diamond is personal graduation. Keep the original ring receipt.
  if (id === '544D701000100003' || id === '544DE11900000003') {
    if (!TmmNewbie.isNewbie(player)) return TmmClaimResult.pass()
    player.tell('Hard Mode is optional after Graduation. Check your own mode with /tmmnewbie status.')
    return TmmClaimResult.interruptFalse()
  }
  const house = id.startsWith('544D7A10') || id === '544D7A0000000001'
  if (!house && id !== '544D709000100001') return TmmClaimResult.pass()

  // RegularHomePower.reward itself can graduate the claimant. Don't let a
  // teammate's unlocked house (or a full inventory) spend this player's choice.
  if (TmmNewbie.isNewbie(player)) {
    if (!house && player.isAdvancementDone('minecraft:story/mine_diamond')) return TmmClaimResult.pass()
    player.tell('Check both tutorial skips yourself, or earn Diamonds! and click Graduate to Normie first.')
    return TmmClaimResult.interruptFalse()
  }
  if (house && (player.isCreative() || player.isSpectator() || player.getInventory().getFreeSlot() < 0)) {
    player.tell('Return in survival with an empty inventory slot to collect your Starter House.')
    return TmmClaimResult.interruptFalse()
  }
  return TmmClaimResult.pass()
}

TmmClaimPre.EVENT.register(Java.cast(TmmClaimPre, tmmIntroClaim))
