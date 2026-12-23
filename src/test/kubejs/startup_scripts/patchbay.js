// Sonda na kompostowniku: ile jest w środku, z pojemnością 8
PatchbayEvents.adapters(event => {
  event.create('composter')
    .block('minecraft:composter')
    .metric('level', 'Compost', block => [Number(block.properties.level), 8])
})
