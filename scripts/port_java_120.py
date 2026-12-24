#!/usr/bin/env python3
"""Writes the 1.20.1 Java from version-1 (written for 1.21.1). Files that differ too much are hand written in
version-1.20.1/src/override and copied over the top."""
import pathlib
import re
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCES = [(ROOT / 'version-1/src/main/java', ROOT / 'version-1.20.1/src/main/java'),
           (ROOT / 'version-1/src/dev/java', ROOT / 'version-1.20.1/src/dev/java')]
SHARED = [(ROOT / 'version-1.21.1/src/main/java', ROOT / 'version-1.20.1/src/main/java')]
# from version-1.21.1: these are the same on 1.20.1
SAME = {'ValueInput.java', 'ValueOutput.java', 'ItemStackTemplate.java'}
OVERRIDE = ROOT / 'version-1.20.1/src/override'


# constructors and calls that moved: (as written for 1.21.1, as 1.20.1 wants it)
CALLS = [
    ('CROP = entity("crop",', 'BiomeTagCondition.register();\n        CROP = entity("crop",'),
    ('getUpdateTag(level.registryAccess())', 'getUpdateTag()'),
    ('Blocks.SHORT_GRASS', 'Blocks.GRASS'),
    ('server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,\n                ResourceLocation.withDefaultNamespace("chests/village/village_plains_house")))',
     'server.getLootData().getLootTable(\n                new ResourceLocation("chests/village/village_plains_house"))'),
    ('new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess())', 'new net.minecraft.network.FriendlyByteBuf(Unpooled.buffer())'),
    ('var tags = server.reloadableRegistries();', 'var tags = server.getLootData();'),
    ('import net.minecraft.network.RegistryFriendlyByteBuf;\n', ''),
    ('Math.ceilDiv(', 'com.itmecasey.heirloomfields.Clamp.ceilDiv('),
    ('scraps.removeFirst();', 'scraps.remove(0);'),
    ('ContainerHelper.loadAllItems(input.tag(), items, input.registries());', 'ContainerHelper.loadAllItems(input.tag(), items);'),
    ('ContainerHelper.saveAllItems(output.tag(), items, output.registries());', 'ContainerHelper.saveAllItems(output.tag(), items);'),
    ('public BlockState playerWillDestroy(', 'public void playerWillDestroy('),
    ('return super.playerWillDestroy(level, pos, state, player);', 'super.playerWillDestroy(level, pos, state, player);'),
    ('import net.minecraft.world.item.crafting.SingleRecipeInput;\n', ''),
    ('List<RecipeHolder<?>>', 'List<net.minecraft.world.item.crafting.Recipe<?>>'),
    ('RecipeHolder<?> holder :', 'net.minecraft.world.item.crafting.Recipe<?> holder :'),
    ('import net.minecraft.world.item.crafting.RecipeHolder;\n', ''),
    ('h -> h.id().toString()', 'h -> h.getId().toString()'),
    ('ResourceLocation id = holder.id();', 'ResourceLocation id = holder.getId();'),
    ('holder.value() instanceof', 'holder instanceof'),
    ('.map(holder -> holder.value()).orElse(null)', '.orElse(null)'),
    ('Items.SHORT_GRASS', 'Items.GRASS'),
    ('new TransparentBlock(', 'new net.minecraft.world.level.block.GlassBlock('),
    ('new net.minecraft.world.level.block.TransparentBlock(', 'new net.minecraft.world.level.block.GlassBlock('),
    ('BlockPos.STREAM_CODEC', 'com.itmecasey.barelycore.api.network.PayloadCodec.of((b, p) -> b.writeBlockPos(p), b -> b.readBlockPos())'),
    # null: as if the hand were empty
    ('ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION', 'null'),
    ('ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION', 'InteractionResult.PASS'),
    ('press.saveWithFullMetadata(level.registryAccess()), level.registryAccess());', 'press.saveWithFullMetadata());'),
    ('getUpdateTag(level.registryAccess()), level.registryAccess());', 'getUpdateTag());'),
    ('seen.loadWithComponents(station.getUpdateTag());', 'seen.load(station.getUpdateTag());'),
    ('sent.getUpdateTag(level.registryAccess())', 'sent.getUpdateTag()'),
    (',\n                net.minecraft.server.level.ClientInformation.createDefault());', ');'),
    ('useWithoutItem(level, null, ', 'use(level, fakePlayer(level), InteractionHand.MAIN_HAND, '),
    ('h.id().getNamespace()', 'h.getId().getNamespace()'),
    ('made.add(h.id().getPath());', 'made.add(h.getId().getPath());'),
    ('import net.minecraft.world.item.crafting.CraftingInput;\n', ''),
    ('CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Content.item("walnut")), cracker));',
     'var input = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {\n'
     '            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {\n'
     '                return ItemStack.EMPTY;\n            }\n\n'
     '            public boolean stillValid(net.minecraft.world.entity.player.Player player) {\n'
     '                return false;\n            }\n        }, 2, 1);\n'
     '        input.setItem(0, new ItemStack(Content.item("walnut")));\n        input.setItem(1, cracker);'),
    ('crack.get().value().', 'crack.get().'),
    ('.configured().nutrition()', '.configured().getNutrition()'),
    ('entity.saveWithFullMetadata(level.registryAccess()), level.registryAccess()))', 'entity.saveWithFullMetadata()))'),
    ('.value().assemble(input, level.registryAccess())', '.value().assemble(input, level.registryAccess())'),
    ('new FenceGateBlock(WoodType.OAK, wood)', 'new FenceGateBlock(wood, WoodType.OAK)'),
    ('new ButtonBlock(Game.woodSet(), 30, base.noCollission().strength(0.5F))',
     'new ButtonBlock(base.noCollission().strength(0.5F), Game.woodSet(), 30, true)'),
    ('new PressurePlateBlock(Game.woodSet(), wood.noCollission())',
     'new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, wood.noCollission(), Game.woodSet())'),
    ('new DoorBlock(Game.woodSet(), wood.noOcclusion())', 'new DoorBlock(wood.noOcclusion(), Game.woodSet())'),
    ('new TrapDoorBlock(Game.woodSet(), wood.noOcclusion())', 'new TrapDoorBlock(wood.noOcclusion(), Game.woodSet())'),
    ('super(wood, properties);', 'super(properties, wood);'),
    ('.eyeHeight(0.5625F)', ''),
    ('stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);',
     'stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));'),
    ('buffer.addVertex(at, c[0], c[1], c[2]).setColor(', 'buffer.vertex(at.pose(), c[0], c[1], c[2]).color('),
    ('.setUv(', '.uv('),
    ('.setOverlay(', '.overlayCoords('),
    ('.setLight(light).setNormal(at, nx, ny, nz);', '.uv2(light).normal(at.normal(), nx, ny, nz).endVertex();'),
]


def convert(text):
    text = text.replace('net.minecraft.resources.ResourceLocation.parse(', 'new net.minecraft.resources.ResourceLocation(')
    text = text.replace('net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(', 'new net.minecraft.resources.ResourceLocation(')
    for later, here in CALLS:
        text = text.replace(later, here)
    # methods later versions added to the game's classes
    text = re.sub(r'@Override\s*\n(\s*)(public boolean isValidBlockState|public int getMaxStackSize\(ItemStack)', r'\n\1\2', text)
    text = text.replace('ResourceLocation.fromNamespaceAndPath(', 'new ResourceLocation(')
    text = text.replace('ResourceLocation.withDefaultNamespace(', 'new ResourceLocation(')
    text = text.replace('ResourceLocation.parse(', 'new ResourceLocation(')
    text = text.replace('.getFirst()', '.get(0)').replace('Math.clamp(', 'com.itmecasey.heirloomfields.Clamp.of(')
    text = text.replace('ItemStack.OPTIONAL_CODEC', 'ItemStack.CODEC').replace('ItemStack.STRICT_CODEC', 'ItemStack.CODEC')
    text = text.replace('isSameItemSameComponents', 'isSameItemSameTags')
    # one use() on this version: null from useItemOn means "as if the hand were empty"
    text = re.sub(r'return super\.useItemOn\(stack, state, level, pos, player, hand, hit\);', 'return null;', text)
    text = text.replace('ItemInteractionResult.', 'InteractionResult.')
    text = re.sub(r'\bItemInteractionResult\b', 'InteractionResult', text)
    text = text.replace('import net.minecraft.world.InteractionResult;\nimport net.minecraft.world.InteractionResult;\n',
                        'import net.minecraft.world.InteractionResult;\n')
    text = re.sub(r'(@Override\s*\n(\s*//[^\n]*\n)?\s*)protected ', r'\1public ', text)
    text = re.sub(r'\b(\w+(?:\.\w+\(\))?)\.consume\(([^;]+?), (player|context\.getPlayer\(\))\);', r'Clamp.consume(\1, \2, \3);', text)
    text = text.replace('getCloneItemStack(LevelReader level,', 'getCloneItemStack(BlockGetter level,')
    text = text.replace('light, OverlayTexture.NO_OVERLAY);\n        if (!boat', 'light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);\n        if (!boat')
    text = text.replace('light, OverlayTexture.NO_OVERLAY);\n        }\n        pose.popPose();\n        super.render', 'light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);\n        }\n        pose.popPose();\n        super.render')
    # network codecs are another class on this version
    text = re.sub(r'\n\s*public static final StreamCodec<[^;]*;', '', text)
    text = re.sub(r'import net\.minecraft\.network\.(codec\.\w+|RegistryFriendlyByteBuf|chat\.ComponentSerialization);\n|import io\.netty\.buffer\.ByteBuf;\n', '', text)
    # no item components on this version; ItemData keeps these in the item's tag
    text = re.sub(r'\n    public static Supplier<DataComponentType<\w+>> \w+;', '', text)
    text = re.sub(r'\n        (TRAITS|GRADE|USES) = BarelyCoreRegistrations[^;]*build\(\)\);', '', text)
    text = re.sub(r'import (net\.minecraft\.core\.component\.DataComponentType|net\.minecraft\.network\.codec\.ByteBufCodecs);\n', '', text)
    return use(text)


def use(text):
    """One use() here, calling the two halves the later versions have."""
    item = ' useItemOn(ItemStack stack' in text
    empty = ' useWithoutItem(BlockState state' in text
    if not item and not empty:
        return text
    text = re.sub(r'@Override\s*\n\s*(public|protected) (InteractionResult use(ItemOn|WithoutItem)\()', r'private \2', text)
    body = []
    if item:
        body.append('InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);')
        body.append('if (result != null) {\n            return result;\n        }')
    body.append('return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;'
                if empty else 'return InteractionResult.PASS;')
    added = ('\n    @Override\n    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,\n'
             '            BlockHitResult hit) {\n        ' + '\n        '.join(body) + '\n    }\n}\n')
    text = text.rstrip()[:-1] + added
    if 'import net.minecraft.world.InteractionHand;' not in text:
        text = text.replace('import net.minecraft.world.InteractionResult;\n', 'import net.minecraft.world.InteractionHand;\nimport net.minecraft.world.InteractionResult;\n')
    return text


def main():
    for source, out in SOURCES:
        shutil.rmtree(out, ignore_errors=True)
    for source, out in SOURCES + SHARED:
        for path in source.rglob('*.java'):
            if (source, out) in SHARED and path.name not in SAME:
                continue
            target = out / path.relative_to(source)
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(convert(path.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')
    for path in OVERRIDE.rglob('*.java'):
        parts = path.relative_to(OVERRIDE).parts
        target = ROOT / 'version-1.20.1/src' / parts[0] / 'java' / pathlib.Path(*parts[1:])
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(convert(path.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')


if __name__ == '__main__':
    main()
