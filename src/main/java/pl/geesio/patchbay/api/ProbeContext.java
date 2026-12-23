package pl.geesio.patchbay.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Maszyna, którą czyta sonda: jej pozycja i ścianka, na której sonda wisi. Chunk jest załadowany. */
public record ProbeContext(ServerLevel level, BlockPos pos, Direction side) {}
