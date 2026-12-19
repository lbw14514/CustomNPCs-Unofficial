package noppes.npcs.mixin.world.level.levelgen;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import noppes.npcs.NPCSpawning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = NoiseBasedChunkGenerator.class, priority = 498)
public class NoiseChunkGeneratorMixin {

   @Inject(
      at = {@At("HEAD")},
      method = {"spawnOriginalMobs"}
   )
   private void spawnOriginalMobs(WorldGenRegion region, CallbackInfo ci) {
      ChunkPos chunkpos = region.getCenter();
      int x = chunkpos.getMinBlockX();
      int z = chunkpos.getMinBlockZ();
      // 2026-12-19 26.1 生成出生点区块时按原版方式在中心区块最高点取群系 否则越界访问不可用区块崩溃
   Biome biome = region.getBiome(chunkpos.getWorldPosition().atY(region.getMaxY())).value();
      NPCSpawning.performLevelGenSpawning(region, biome, x, z, region.getRandom());
   }

}
