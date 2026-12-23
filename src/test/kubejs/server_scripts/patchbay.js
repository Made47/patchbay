PatchbayEvents.ruleChanged(event => {
  if (event.metric.adapter() != 'kubejs:composter') return
  // pozycja sondy względem szafy, tak jak w KubeJSTests
  let amount = Patchbay.read(event.level, event.block.pos.offset(2, 1, 2), 'kubejs:composter', 'level')
  if (event.number == 1 && event.oldState == 'idle' && event.state == 'active' && event.value == 75 && amount == 6) {
    event.block.up.set('minecraft:gold_block')
  }
})
