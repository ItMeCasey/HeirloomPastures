package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.Events;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Platform;
import com.itmecasey.heirloompastures.Traits;
import java.util.function.Supplier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Entity data and the four entity events Barely Core does not offer, on NeoForge. */
final class NeoForgePlatform implements Platform {
    private Supplier<AttachmentType<AnimalData>> data;

    @Override
    public AnimalData data(Entity entity) {
        return entity.getExistingData(data.get()).orElse(null);
    }

    @Override
    public void setData(Entity entity, AnimalData value) {
        entity.setData(data.get(), value);
    }

    void register() {
        // core-bypass: Core has no entity data attachments
        data = BarelyCoreRegistrations.register(ModInfo.ID, NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "animal",
                name -> AttachmentType.builder(() -> AnimalData.of(0, Traits.WILD))
                        .serialize(AnimalData.CODEC.fieldOf("animal")).sync(AnimalData.STREAM_CODEC).build());
        // core-bypass: Core has no entity join, entity interact, breeding or drops events
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> Events.join(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, event -> { // core-bypass: no entity interact event
            if (Events.interact(event.getEntity(), event.getHand(), event.getTarget())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener(BabyEntitySpawnEvent.class, // core-bypass: no breeding event
                event -> Events.breed(event.getChild(), event.getParentA(), event.getParentB()));
        NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, event -> event.getDrops() // core-bypass: no drops event
                .addAll(Events.drops(event.getEntity(), event.getSource(), event.getDrops())));
    }
}
