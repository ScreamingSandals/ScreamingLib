import me.kcra.takenaka.generator.accessor.model.FieldAccessor
import me.kcra.takenaka.generator.accessor.naming.StandardNamingStrategies
import me.kcra.takenaka.generator.accessor.naming.ForwardingNamingStrategy
import me.kcra.takenaka.generator.accessor.naming.prefixed
import org.screamingsandals.gradle.builder.*

plugins {
    alias(libs.plugins.takenaka)
}

dependencies {
    mappingBundle(libs.takenaka.mappings)
    implementation(libs.takenaka.runtime)
}

configureShadowPlugin {
    relocate("me.kcra.takenaka.accessor", "org.screamingsandals.lib.impl.ext.takenaka")

    exclude("org/intellij/lang/annotations/**")
    exclude("org/jetbrains/annotations/**")
}

// after any changes in this file, please run the generateAccessors task to see changes in your ide

class SlibNamingStrategy(accessorPackage: String)
    : ForwardingNamingStrategy(StandardNamingStrategies.SEMI_QUALIFIED.prefixed(accessorPackage)) {
    companion object {
        @JvmStatic
        private val serialVersionUID = 1L
    }

    override fun constant(model: FieldAccessor, index: Int): String {
        val fieldName = "CONST_${model.upperName}"
        return if (index != 0) "${fieldName}_$index" else fieldName
    }
}

accessors {
    // uncomment this and remove the mappingBundle dependency,
    // if you want to develop against custom versions
    /*versionRange('1.8.8', '26.4.1') {
        // exclude 1.20, 1.20.3, 1.20.5 and 1.21.2 - hotfixed versions
        // exclude 1.16 and 1.10.1, they don't have most mappings and are basically not used at all
        // exclude 1.8.9, client-only update - no Spigot mappings, no thank you
        // exclude 1.9.1 and 1.9.3 - no mappings at all
        exclude '1.16', '1.10.1', '1.8.9', '1.9.1', '1.9.3', '1.20', '1.20.3', '1.20.5', '1.21.2'

        // include only releases, no snapshots
        includeTypes 'release'
    }*/

    namespaces("mojang", "spigot")
    accessorType("reflection")
    mappingWebsite("https://mappings.dev")

    namingStrategy(SlibNamingStrategy("org.screamingsandals.lib.impl.nms.accessors"))

    mapClass("net.minecraft.resources.Identifier") {
        constructor(String::class) // <= 1.20.6
        method("net.minecraft.resources.Identifier", "tryParse", String::class) // 1.13+
    }

    val Component = mapClass("net.minecraft.network.chat.Component") {
        getter(String::class, "coloredString") //method String, 'func_150254_d' // get legacy string
    }
    mapClass("net.minecraft.network.chat.ComponentSerialization") {
        field("com.mojang.serialization.Codec", "CODEC")
    }

    val EntityType = mapClass("net.minecraft.world.entity.EntityType") {
        method("java.util.Optional", "byString", String::class) // 1.14+
        method("net.minecraft.entity.EntityType", "func_200713_a", String::class) // 1.13.X, Searge mapped
        field("net.minecraft.util.registry.RegistryNamespaced", "field_191308_b") // 1.11 - 1.12.2 - map from resource location to class type, Searge mapped
        field("java.util.Map", "field_75624_e") // <= 1.10.2, Searge mapped

        field("java.util.Map", "field_75625_b") // <= 1.10.2 - map from string to class type, Searge mapped
        method("java.lang.Class", "func_201760_c") // 1.13.X - entity class type, Searge mapped
        field("net.minecraft.world.entity.EntityType\$EntityFactory", "factory") // 1.14+ - factory method
    }

    mapClass("net.minecraft.core.Registry") {
        field("net.minecraft.core.DefaultedRegistry", "ENTITY_TYPE") // <= 1.19.2
        method("int", "getId", "java.lang.Object")
        method("java.util.Optional", "getOptional", "net.minecraft.resources.Identifier")
    }

    mapClass("net.minecraft.core.registries.BuiltInRegistries") {
        field("net.minecraft.core.DefaultedRegistry", "ENTITY_TYPE")
    }

    mapClass("net.minecraft.core.MappedRegistry") {
        methodInferred("func_148757_b", "1.8.8", "java.lang.Object") // <= 1.13
        method("java.lang.Object", "func_177774_c", "java.lang.Object") // < 1.13
    }

    var SynchedEntityData = mapClass("net.minecraft.network.syncher.SynchedEntityData") {
        method("void", "watch", "int", "java.lang.Object") // 1.8.8 compat - bossbar - 1.8.8 ONLY method
    }

    var Entity = mapClass("net.minecraft.world.entity.Entity") {
        getter(SynchedEntityData, "entityData") // DataWatcher
        methodChain {
            item("net.minecraft.world.level.Level", "getCommandSenderWorld")
            item("net.minecraft.world.level.Level", "level")
        }
        setter("boolean", "invisible")
        getter("boolean", "invisible")
        setter(String::class, "customName")
        setter(Component, "customName")
        method("void", "absSnapTo", "double", "double", "double", "float", "float")
        method("boolean", "startRiding", this.name, "boolean")
        method("void", "stopRiding")
        field("int", "entityCount")
        field("java.util.concurrent.atomic.AtomicInteger", "ENTITY_COUNTER")
    }

    var InteractionHand = mapClass("net.minecraft.world.InteractionHand") {
        enumConstant("MAIN_HAND")
        enumConstant("OFF_HAND")
    }

    // 1.8.8 compat - Attributes (LivingEntity requires to be defined earlier)
    var Attribute = mapClass("net.minecraft.world.entity.ai.attributes.Attribute") {
        getter("double", "defaultValue")
    }

    var CombatTracker = mapClass("net.minecraft.world.damagesource.CombatTracker") {
        getter(Component, "deathMessage")
        method("void", "recheckStatus")
    }

    var LivingEntity = mapClass("net.minecraft.world.entity.LivingEntity") { // 1.8.8 compat - BossBar
        method("net.minecraft.world.entity.ai.attributes.AttributeInstance", "getAttribute", Attribute) // 1.8.8 compat - Attributes
        field("int", "removeArrowTime")
        getter("int", "arrowCount")
        setter("int", "arrowCount")
        method("boolean", "doHurtTarget", Entity) // <= 1.21.1, no longer needed
        method("void", "swing", InteractionHand)
        getter("float", "absorptionAmount")
        setter("float", "absorptionAmount")
        getter("net.minecraft.world.entity.ai.attributes.AttributeMap", "attributes")
        getter(CombatTracker, "combatTracker")
    }

    var Mob = mapClass("net.minecraft.world.entity.Mob") {
        setter("boolean", "noAi") // 1.8.8
        getter("boolean", "noAi") // 1.8.8
        setter(LivingEntity, "target")
        getter(LivingEntity, "target")

        field("net.minecraft.world.entity.ai.goal.GoalSelector", "goalSelector")
        field("net.minecraft.world.entity.ai.goal.GoalSelector", "targetSelector")
    }
    // end 1.8.8 compat

    mapClass("net.minecraft.core.RegistryAccess") {
        field("net.minecraft.core.RegistryAccess\$Frozen", "EMPTY")
    }

    mapClass("net.minecraft.network.chat.Component\$Serializer") {
        // We do not really care whether it's MutableComponent or not, it implements Component anyways and we do not use anything extra from MutableComponent class
        methodChain {
            item("net.minecraft.network.chat.MutableComponent", "fromJson", String::class) // 1.16.1 - 1.20.5
            item(Component, "fromJson", String::class) // up to 1.15.2
        }
        method("net.minecraft.network.chat.MutableComponent", "fromJsonLenient", String::class, "net.minecraft.core.HolderLookup\$Provider") // 1.20.5+
    }

    var Goal = mapClass("net.minecraft.world.entity.ai.goal.Goal") {
        method("boolean", "canUse")
        method("boolean", "canContinueToUse")
        method("void", "start")
        method("void", "stop")
        method("void", "tick")

        getter("java.util.EnumSet", "flags") // >= 1.14
    }

    mapClass("net.minecraft.world.entity.ai.goal.Goal\$Flag") {
        enumConstant("TARGET")
    }

    mapClass("net.minecraft.world.entity.ai.goal.GoalSelector") {
        field("java.util.Set", "availableGoals") // 1.14+
        fieldChain {
            item("java.util.List", "field_75782_a")
            item("java.util.Set", "field_75782_a") // 1.8.8
        }

        method("void", "addGoal", "int", Goal)
        method("void", "removeGoal", Goal)
    }

    mapClass("net.minecraft.world.entity.ai.goal.WrappedGoal") { // 1.14+
        getter(Goal, "goal")
    }

    mapClass("net.minecraft.server.VVV.PathfinderGoalSelector\$PathfinderGoalSelectorItem") { // 1.8.8-1.13.2, Spigot mapped
        field("net.minecraft.entity.ai.EntityAIBase", "field_75733_a") // Searge mapped
    }

    // Goals
    mapClass("net.minecraft.world.entity.ai.goal.AvoidEntityGoal")
    mapClass("net.minecraft.world.entity.ai.goal.BegGoal")
    mapClass("net.minecraft.world.entity.ai.goal.BreakDoorGoal")
    mapClass("net.minecraft.world.entity.ai.goal.BreathAirGoal")
    mapClass("net.minecraft.world.entity.ai.goal.BreedGoal")
    mapClass("net.minecraft.world.entity.ai.goal.CatLieOnBedGoal")
    mapClass("net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal")
    mapClass("net.minecraft.world.entity.ai.goal.ClimbOnTopOfPowderSnowGoal")
    mapClass("net.minecraft.world.entity.ai.goal.DolphinJumpGoal")
    mapClass("net.minecraft.world.entity.ai.goal.DoorInteractGoal")
    mapClass("net.minecraft.world.entity.ai.goal.EatBlockGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FleeSunGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FloatGoal") {
        constructor(Mob)
    }
    mapClass("net.minecraft.world.entity.ai.goal.FollowBoatGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FollowMobGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FollowOwnerGoal")
    mapClass("net.minecraft.world.entity.ai.goal.FollowParentGoal")
    mapClass("net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal")
    mapClass("net.minecraft.world.entity.ai.goal.InteractGoal")
    mapClass("net.minecraft.world.entity.ai.goal.JumpGoal")
    mapClass("net.minecraft.world.entity.ai.goal.LandOnOwnersShoulderGoal")
    mapClass("net.minecraft.world.entity.ai.goal.LeapAtTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.LlamaFollowCaravanGoal")
    mapClass("net.minecraft.world.entity.ai.goal.LookAtPlayerGoal")
    mapClass("net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal")
    mapClass("net.minecraft.world.entity.ai.goal.MeleeAttackGoal") {
        constructor("net.minecraft.world.entity.PathfinderMob", "double", "boolean")
    }
    mapClass("net.minecraft.world.entity.ai.goal.MoveBackToVillageGoal")
    mapClass("net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal")
    mapClass("net.minecraft.world.entity.ai.goal.MoveToBlockGoal")
    mapClass("net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal")
    mapClass("net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.OcelotAttackGoal")
    mapClass("net.minecraft.world.entity.ai.goal.OfferFlowerGoal")
    mapClass("net.minecraft.world.entity.ai.goal.OpenDoorGoal")
    mapClass("net.minecraft.world.entity.ai.goal.PanicGoal")
    mapClass("net.minecraft.world.entity.ai.goal.PathfindToRaidGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RandomLookAroundGoal") {
        constructor(Mob)
    }
    mapClass("net.minecraft.world.entity.ai.goal.RandomStandGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RandomStrollGoal") {
        constructor("net.minecraft.world.entity.PathfinderMob", "double")
    }
    mapClass("net.minecraft.world.entity.ai.goal.RandomSwimmingGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RangedAttackGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RangedBowAttackGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RemoveBlockGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RestrictSunGoal")
    mapClass("net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal")
    mapClass("net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal")
    mapClass("net.minecraft.world.entity.ai.goal.StrollThroughVillageGoal")
    mapClass("net.minecraft.world.entity.ai.goal.SwellGoal")
    mapClass("net.minecraft.world.entity.ai.goal.TemptGoal")
    mapClass("net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal")
    mapClass("net.minecraft.world.entity.ai.goal.TryFindWaterGoal")
    mapClass("net.minecraft.world.entity.ai.goal.UseItemGoal")
    mapClass("net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal")
    mapClass("net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal")
    mapClass("net.minecraft.world.entity.ai.goal.ZombieAttackGoal")

    // Target goals
    mapClass("net.minecraft.world.entity.ai.goal.target.TargetGoal")

    mapClass("net.minecraft.world.entity.ai.goal.target.DefendVillageTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal") {
        constructor("net.minecraft.world.entity.PathfinderMob", "java.lang.Class[]") // 1.14+
        constructor("net.minecraft.server.VVV.EntityCreature", "boolean", "java.lang.Class[]") // <= 1.13.2, Spigot mapped
    }
    mapClass("net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal") {
        constructor(Mob, "java.lang.Class", "boolean") // 1.14+
        constructor("net.minecraft.server.VVV.EntityCreature", "java.lang.Class", "boolean") // <= 1.13.2, Spigot mapped
    }
    mapClass("net.minecraft.world.entity.ai.goal.target.NearestAttackableWitchTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.NearestHealableRaiderTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal")
    mapClass("net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal")

    mapClass("net.minecraft.world.entity.decoration.ArmorStand")

    mapClass("net.minecraft.world.entity.player.Player") {
        method("void", "attack", Entity)
        method("void", "removeEntitiesOnShoulder")
    }

    mapClass("net.minecraft.server.level.ServerPlayer") {
        field("net.minecraft.server.network.ServerGamePacketListenerImpl", "connection")
        field("int", "latency")
        setter(Entity, "camera")
        method("void", "tellNeutralMobsThatIDied")
    }

    mapClass("net.minecraft.world.entity.projectile.FishingHook")

    mapClass("net.minecraft.world.entity.LightningBolt")

    var FriendlyByteBuf = mapClass("net.minecraft.network.FriendlyByteBuf") {
        constructor("io.netty.buffer.ByteBuf")
        var frByteBuf = this.name
        methodChain {
            item(frByteBuf, "writeNbt", "net.minecraft.nbt.Tag") // 1.20.2+, it's just more lenient, we use it with CompoundTag anyways
            item(frByteBuf, "writeNbt", "net.minecraft.nbt.CompoundTag") // <= 1.20.1
            item("void", "func_150786_a", "net.minecraft.nbt.NBTTagCompound") // 1.8.8, Searge mapped
        }
    }

    var Packet = mapClass("net.minecraft.network.protocol.Packet")

    mapClass("net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket") { // <= 1.20.1 known as game.ClientboundCustomPayloadPacket; 1.20.2+ new name
        constructor(String::class, "net.minecraft.server.VVV.PacketDataSerializer") // pre-1.13, Spigot mapped
        constructor("net.minecraft.resources.ResourceLocation", FriendlyByteBuf) // 1.13+
    }

    mapClass("net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket") {
        constructor("int[]") // 1.8.8 compat - bossbar
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket") {
        field("int", "entityId") // TODO: This field is required by SBA, not Slib; accessor generation for this field should be moved to SBA repository
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket") {
        field("int", "entity") // TODO: This field is required by SBA, not Slib; accessor generation for this field should be moved to SBA repository
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundRotateHeadPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket\$Rot")
    mapClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket\$Pos")
    mapClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket\$PosRot")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket") {
        constructor("int", SynchedEntityData, "boolean") // 1.8.8 compat - bossbar
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket") {
        constructor(Entity) // 1.8.8 compat - bossbar
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetExperiencePacket")

    mapClass("net.minecraft.network.protocol.game.ClientboundAddPlayerPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundOpenBookPacket") {
        constructor()
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket") // < 1.19.2 known as ClientboundPlayerInfoPacket; 1.19.3+ new name
    mapClass("net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket") // 1.19.3+
    mapClass("net.minecraft.network.protocol.game.ClientboundTabListPacket") {
        constructor()
        constructor(Component, Component)
        field(Component, "header")
        field(Component, "footer")
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetObjectivePacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetScorePacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundResetScorePacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundAddMobPacket") {
        constructor(LivingEntity) // 1.8.8 compat - bossbar
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundAddEntityPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket")
    mapClass("net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket")

    /* SPECTATOR start - Spigot implementation (no-legacy text) */
    // Titles <= 1.16.5
    var ClientboundSetTitlesPacket_Type = mapClass("net.minecraft.network.protocol.game.ClientboundSetTitlesPacket\$Type") {
        enumConstant("TITLE")
        enumConstant("SUBTITLE")
        enumConstant("ACTIONBAR")
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundSetTitlesPacket") {
        constructor("int", "int", "int")
        constructor(ClientboundSetTitlesPacket_Type, Component)
    }
    // Titles >= 1.17
    mapClass("net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket") {
        constructor(Component)
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket") {
        constructor(Component)
    }
    mapClass("net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket") {
        constructor("int", "int", "int")
    }
    /* SPECTATOR end */

    var ServerboundInteractPacket_Action = mapClass("net.minecraft.network.protocol.game.ServerboundInteractPacket\$Action") {
        enumConstant("ATTACK")
    }

    mapClass("net.minecraft.network.protocol.game.ServerboundInteractPacket") {
        field("int", "entityId")
        field(ServerboundInteractPacket_Action, "action")
        field(ServerboundInteractPacket_Action, "ATTACK_ACTION")
    }

    mapClass("net.minecraft.network.protocol.game.ServerboundAttackPacket") {
        method("int", "entityId")
    }

    mapClass("net.minecraft.world.item.Item") {
        field("net.minecraft.server.VVV.RegistryMaterials", "REGISTRY") // <= 1.13

        method("int", "getId", this.name)
    }

    // new way of getting protocol
    mapClass("net.minecraft.SharedConstants") {
        getter("int", "protocolVersion")
    }

    var ServerStatus_Version = mapClass("net.minecraft.network.protocol.status.ServerStatus\$Version") {
        getterChain("int", "protocol") // 1.19.4 - compatible change: ServerStatus$Version is now record, so the method got renamed
    }

    // old way of getting protocol
    var ServerStatus = mapClass("net.minecraft.network.protocol.status.ServerStatus") {
        getter(ServerStatus_Version, "version") // -1.19.3
        method("java.util.Optional", "version") // 1.19.4+ - incompatible change: the method now returns Optional instead of nullable object
    }

    var ServerConnectionListener = mapClass("net.minecraft.server.network.ServerConnectionListener") {
        field("java.util.List", "channels")
    }

    mapClass("net.minecraft.server.MinecraftServer") {
        field(ServerStatus, "status")
        field(ServerConnectionListener, "connection")
        field("com.mojang.datafixers.DataFixer", "fixerUpper")
        field("net.minecraft.server.VVV.DataConverterManager", "dataConverterManager")
        method("net.minecraft.core.RegistryAccess\$Frozen", "registryAccess")
    }

    mapClass("net.minecraft.world.level.block.Block") {
        method("int", "getId", "net.minecraft.world.level.block.state.BlockState")
        method("net.minecraft.server.VVV.IBlockData", "fromLegacyData", "int") // Spigot mapped
    }

    mapClass("net.minecraft.network.protocol.PacketFlow") {
        enumConstant("CLIENTBOUND")
    }

    mapClass("net.minecraft.network.ConnectionProtocol") {
        enumConstant("PLAY")
        field("java.util.Map", "flows") // new, <= 1.20.4
        field("java.util.Map", "packets") // old
    }

    var ConnectionProtocol_PacketSet = mapClass("net.minecraft.network.ConnectionProtocol\$PacketSet") { // <= 1.20.4
        methodChain {
            item("int", "getId", "java.lang.Class")
            item("java.lang.Integer", "getId", "java.lang.Class")
        } // 1.19.4: compatible change - return type changed from boxed Integer to primitive int
    }

    mapClass("net.minecraft.network.ConnectionProtocol\$CodecData") { // 1.20.2-1.20.4
        field(ConnectionProtocol_PacketSet, "packetSet")
    }

    // 1.20.5+ - Registry-backed protocol info
    mapClass("net.minecraft.network.protocol.game.GameProtocols") {
        fieldInferred("CLIENTBOUND_TEMPLATE", "1.21.4") // "net.minecraft.network.ProtocolInfo\$Details"

        // 1.21.5+
        field("net.minecraft.network.protocol.SimpleUnboundProtocol", "CLIENTBOUND_TEMPLATE")
    }
    mapClass("net.minecraft.network.ProtocolInfo") {
        method("net.minecraft.network.codec.StreamCodec", "codec")
    }
    mapClass("net.minecraft.network.ProtocolInfo\$Details") {
        method("net.minecraft.network.ProtocolInfo", "bind", "java.util.function.Function")
    }
    mapClass("net.minecraft.network.protocol.SimpleUnboundProtocol") {
        method("net.minecraft.network.ProtocolInfo", "bind", "java.util.function.Function")
    }
    mapClass("net.minecraft.network.codec.IdDispatchCodec") {
        field("it.unimi.dsi.fastutil.objects.Object2IntMap", "toId")
    }
    mapClass("net.minecraft.network.protocol.PacketType") {
        method("net.minecraft.network.protocol.PacketFlow", "flow")
        method("net.minecraft.resources.Identifier", "id")
    }
    mapClass("net.minecraft.network.codec.StreamEncoder") {
        method("void", "encode", "java.lang.Object", "java.lang.Object")
    }
    mapClass("net.minecraft.network.codec.StreamDecoder") {
        method("java.lang.Object", "decode", "java.lang.Object")
    }
    mapClass("net.minecraft.core.component.DataComponentPatch") {
        field("net.minecraft.network.codec.StreamCodec", "STREAM_CODEC")
    }
    mapClass("net.minecraft.network.RegistryFriendlyByteBuf") {
        constructor("io.netty.buffer.ByteBuf", "net.minecraft.core.RegistryAccess")
    }

    var Connection = mapClass("net.minecraft.network.Connection") {
        field("io.netty.channel.Channel", "channel")
    }

    mapClass("net.minecraft.server.network.ServerGamePacketListenerImpl") {
        field(Connection, "connection") // <= 1.20.1
        method("void", "send", Packet) // <= 1.20.1
    }

    mapClass("net.minecraft.server.network.ServerCommonPacketListenerImpl") {
        field(Connection, "connection") // 1.20.2+
        field("boolean", "suspendFlushingOnServerThread")
        method("void", "send", Packet) // 1.20.2+
    }

    var Tag = mapClass("net.minecraft.nbt.Tag") {
        method("java.util.Optional", "asString")
        method(String::class, "getAsString")
    }

    mapClass("net.minecraft.nbt.ByteArrayTag") {
        constructor("byte[]")
        method("byte[]", "getAsByteArray")
    }

    mapClass("net.minecraft.nbt.ByteTag") {
        constructor("byte")
        method("byte", "byteValue")
        method(this.name, "valueOf", "byte")
    }

    val CompoundTag = mapClass("net.minecraft.nbt.CompoundTag") {
        constructor()
        method("java.util.Set", "keySet")
        method(Tag, "get", String::class)
        methodChain {
            item("void", "remove", String::class)
            item(Tag, "remove", String::class)
        }

        val cmpTagName = this.name
        methodChain {
            item(Tag, "put", String::class, Tag)
            item("void", "set", String::class, "net.minecraft.server.VVV.NBTBase") // Spigot mapped
        }
        methodChain {
            item(cmpTagName, "merge", cmpTagName)
            item("void", "func_179237_a", "net.minecraft.nbt.NBTTagCompound") // Searge mapped
        } // 1.13 method returns `this` for chaining
    }

    mapClass("net.minecraft.nbt.DoubleTag") {
        constructor("double")
        method("double", "doubleValue")
        method(this.name, "valueOf", "double") // 1.15+
    }

    mapClass("net.minecraft.nbt.FloatTag") {
        constructor("float")
        method("float", "floatValue")
        method(this.name, "valueOf", "float") // 1.15+
    }

    mapClass("net.minecraft.nbt.IntArrayTag") {
        constructor("int[]")
        method("int[]", "getAsIntArray")
    }

    mapClass("net.minecraft.nbt.IntTag") {
        constructor("int")
        method("int", "intValue")
        method(this.name, "valueOf", "int") // 1.15+
    }

    mapClass("net.minecraft.nbt.ListTag") {
        constructor()
        method("int", "size")
        methodChain {
            item(Tag, "get", "int")
            item("net.minecraft.nbt.NBTBase", "func_179238_g", "int") // Searge mapped
        }
        methodChain {
            item("boolean", "add", "net.minecraft.server.VVV.NBTBase") // Spigot mapped
            item("void", "add", "net.minecraft.server.VVV.NBTBase") // Spigot mapped
        } // <= 1.13.2
    }

    mapClass("net.minecraft.nbt.LongArrayTag") { // 1.12+
        constructor("long[]")
        method("long[]", "getAsLongArray") // 1.13+
        fieldInferred("field_193587_b", "1.12.2") // 1.12.x // TODO: can't be requested without inferred
    }

    mapClass("net.minecraft.nbt.LongTag") {
        constructor("long")
        method("long", "longValue")
        method(this.name, "valueOf", "long") // 1.15+
    }

    mapClass("net.minecraft.nbt.ShortTag") {
        constructor("short")
        method("short", "shortValue")
        method(this.name, "valueOf", "short") // 1.15+
    }

    mapClass("net.minecraft.nbt.StringTag") {
        constructor(String::class)
        method(this.name, "valueOf", String::class) // 1.15+
    }


    mapClass("net.minecraft.world.item.ItemStack") {
        method(this.name, "copy")
        method(CompoundTag, "save", CompoundTag)
        method(CompoundTag, "getTag")
        method("void", "setTag", CompoundTag)
        getter("net.minecraft.world.item.Item", "item")

        // 1.20.5+
        method("java.util.Optional", "parse", "net.minecraft.core.HolderLookup\$Provider", Tag) // <= 1.21.5
        method(Tag, "save", "net.minecraft.core.HolderLookup\$Provider", Tag)
        method("net.minecraft.core.component.DataComponentPatch", "getComponentsPatch")
        field("com.mojang.serialization.Codec", "CODEC") // 1.21.6+
    }

    mapClass("net.minecraft.core.HolderLookup\$Provider") {
        method("net.minecraft.resources.RegistryOps", "createSerializationContext", "com.mojang.serialization.DynamicOps")
    }

    // 1.10.x compat
    var EnumZombieType = mapClass("net.minecraft.server.VVV.EnumZombieType") { // Spigot mapped
        enumConstant("HUSK")
    }

    mapClass("net.minecraft.world.entity.monster.zombie.Zombie") {
        setter(EnumZombieType, "villagerType") // Spigot mapped
        getter(EnumZombieType, "villagerType") // Spigot mapped
        field(Attribute, "SPAWN_REINFORCEMENTS_CHANCE")
    }

    /* 1.8.8 compat start */
    // Particles
    var EnumParticle = mapClass("net.minecraft.server.VVV.EnumParticle") { // Spigot mapped
        method("net.minecraft.util.EnumParticleTypes", "func_179342_a", "int") // Searge mapped
    }

    mapClass("net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket") {
        constructor(EnumParticle, "boolean", "float", "float", "float", "float", "float", "float", "float", "int", "int[]") // Spigot mapped
    }

    mapClass("net.minecraft.server.level.ServerLevel") {
        field("java.util.concurrent.atomic.AtomicInteger", "ENTITY_COUNTER") // 26.2+
        method("void", "func_180505_a", "net.minecraft.util.EnumParticleTypes", "boolean", "double", "double", "double", "int", "double", "double", "double", "double", "int[]") // Searge mapped
    }

    // Attributes
    mapClass("net.minecraft.world.entity.ai.attributes.Attributes") {
        // 1.8.8-1.15.2
        field(Attribute, "MAX_HEALTH")
        field(Attribute, "FOLLOW_RANGE")
        field(Attribute, "KNOCKBACK_RESISTANCE")
        field(Attribute, "MOVEMENT_SPEED")
        field(Attribute, "FLYING_SPEED")
        field(Attribute, "ATTACK_DAMAGE")
        field(Attribute, "ATTACK_SPEED")
        field(Attribute, "ARMOR")
        field(Attribute, "ARMOR_TOUGHNESS")
        field(Attribute, "LUCK")
    }

    mapClass("net.minecraft.world.entity.animal.equine.Horse") {
        field("net.minecraft.server.VVV.IAttribute", "attributeJumpStrength") // Spigot mapped
    }

    var AttributeModifier = mapClass("net.minecraft.world.entity.ai.attributes.AttributeModifier") {
        getter("double", "amount") // amount
        method("int", "func_111169_c") // operation (ordered: 0,1,2), Searge mapped
        getter(String::class, "name") // name
        getter("java.util.UUID", "id") // unique id

        constructor("java.util.UUID", String::class, "double", "int")
    }

    mapClass("net.minecraft.world.entity.ai.attributes.AttributeInstance") {
        constructor(Attribute, "java.util.function.Consumer") // <= 1.20.5
        constructor("net.minecraft.core.Holder", "java.util.function.Consumer") // 1.20.5+
        setter("double", "baseValue") // set base value

        getter(Attribute, "attribute") // attribute type
        getter("double", "baseValue") // get base value
        methodChain {
            item("java.util.Set", "getModifiers")
            item("java.util.Collection", "getModifiers")
        } // get modifiers
        method("void", "addModifier", AttributeModifier) // add modifier
        method("void", "removeModifier", AttributeModifier) // remove modifier
        getter("double", "value") // get value
    }

    var AttributeSupplier = mapClass("net.minecraft.world.entity.ai.attributes.AttributeSupplier") {
        field("java.util.Map", "instances")
    }

    mapClass("net.minecraft.world.entity.ai.attributes.AttributeMap") {
        method("net.minecraft.world.entity.ai.attributes.AttributeInstance", "registerAttribute", Attribute) // old
        // new
        field(AttributeSupplier, "supplier")
    }


    // BossBars

    mapClass("net.minecraft.world.entity.boss.wither.WitherBoss") {
        constructor("net.minecraft.server.VVV.World") // Spigot mapped
    }

    mapClass("net.minecraft.world.entity.boss.enderdragon.EnderDragon") {
        constructor("net.minecraft.server.VVV.World") // Spigot mapped
    }

    mapClass("net.minecraft.network.protocol.game.ClientboundChatPacket") {
        constructor("net.minecraft.server.VVV.IChatBaseComponent", "byte") // Spigot mapped
    }

    mapClass("net.minecraft.world.level.block.entity.BlockEntity") {
        method("void", "setChanged")
    }

    mapClass("net.minecraft.server.VVV.TileEntityFlowerPot") { // Spigot mapped
        method("void", "func_145964_a", "net.minecraft.item.Item", "int") // Searge mapped
        getter("net.minecraft.server.VVV.Item", "item") // Spigot mapped
        getter("int", "data")
    }

    /* 1.8.8 compat end */

    mapClass("net.minecraft.world.entity.item.PrimedTnt") {
        field(LivingEntity, "owner") // <= 1.16.3
    }

    mapClass("net.minecraft.world.entity.EntityType\$EntityFactory") {
        method(Entity, "create", EntityType, "net.minecraft.world.level.Level")
    }

    mapClass("net.minecraft.world.entity.ExperienceOrb") {
        method("int", "getExperienceValue", "int")
    }

    // Datafixer
    mapClass("net.minecraft.util.datafix.fixes.References") {
        fieldChain {
            item("com.mojang.datafixers.DSL\$TypeReference", "ITEM_STACK")
            item("net.minecraft.server.VVV.DataConverterTypes", "ITEM_INSTANCE")
        }
    }
    mapClass("net.minecraft.server.VVV.DataConverterManager") {
        field("int", "field_188262_d")
        method("net.minecraft.nbt.NBTTagCompound", "func_188251_a", "net.minecraft.util.datafix.IFixType", "net.minecraft.nbt.NBTTagCompound", "int")
    }
    mapClass("net.minecraft.nbt.NbtOps") {
        field(this.name, "INSTANCE")
    }
}

tasks.findByName("sourceJar")?.let {
    tasks.named("sourceJar") {
        dependsOn("generateAccessors")
    }
}
