// Only the player who submitted the checkmark gets this personal confirmation.
// Teammates with an already checked box can still click their own confirmation.
function tmmConfirmSkip(event) {
  const player = event.getPlayer()
  if (!player) return
  for (const reward of event.getObject().getRewards()) {
    if (reward.hasTag('tmm_skip')) event.event.getData().claimReward(player, reward, false)
  }
}

FTBQuestsEvents.completed('544D820100000009', tmmConfirmSkip)
FTBQuestsEvents.completed('544D82010000000A', tmmConfirmSkip)
