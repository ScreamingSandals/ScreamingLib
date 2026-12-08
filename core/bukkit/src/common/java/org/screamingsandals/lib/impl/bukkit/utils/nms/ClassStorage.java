/*
 * Copyright 2026 ScreamingSandals
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.screamingsandals.lib.impl.bukkit.utils.nms;

import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.screamingsandals.lib.impl.bukkit.utils.DataFixerUtils;
import org.screamingsandals.lib.impl.nms.accessors.core.RegistryAccessor;
import org.screamingsandals.lib.impl.nms.accessors.core.MappedRegistryAccessor;
import org.screamingsandals.lib.impl.nms.accessors.core.RegistryAccessAccessor;
import org.screamingsandals.lib.impl.nms.accessors.core.registries.BuiltInRegistriesAccessor;
import org.screamingsandals.lib.impl.nms.accessors.network.chat.Component$SerializerAccessor;
import org.screamingsandals.lib.impl.nms.accessors.network.chat.ComponentSerializationAccessor;
import org.screamingsandals.lib.impl.nms.accessors.network.protocol.PacketAccessor;
import org.screamingsandals.lib.impl.nms.accessors.resources.IdentifierAccessor;
import org.screamingsandals.lib.impl.nms.accessors.server.level.ServerPlayerAccessor;
import org.screamingsandals.lib.impl.nms.accessors.server.network.ServerCommonPacketListenerImplAccessor;
import org.screamingsandals.lib.impl.nms.accessors.server.network.ServerGamePacketListenerImplAccessor;
import org.screamingsandals.lib.impl.nms.accessors.world.entity.EntityTypeAccessor;
import org.screamingsandals.lib.impl.nms.accessors.world.item.ItemStackAccessor;
import org.screamingsandals.lib.spectator.Component;
import org.screamingsandals.lib.utils.Preconditions;
import org.screamingsandals.lib.utils.reflect.InvocationResult;
import org.screamingsandals.lib.utils.reflect.Reflect;

import java.util.Map;
import java.util.Optional;

@UtilityClass
public class ClassStorage {
	public static final @NotNull String CB_PACKAGE = Bukkit.getServer().getClass().getPackage().getName();

	// CraftBukkit classes
	@UtilityClass
	public static final class CB {
		public static final Class<?> CraftAttribute = Reflect.getClassSafe(CB_PACKAGE + ".attribute.CraftAttribute");
		public static final Class<?> CraftAttributeMap = Reflect.getClassSafe(CB_PACKAGE + ".attribute.CraftAttributeMap");
		public static final Class<?> CraftItemStack = Reflect.getClassSafe(CB_PACKAGE + ".inventory.CraftItemStack");
		public static final Class<?> CraftMagicNumbers = Reflect.getClassSafe(CB_PACKAGE + ".util.CraftMagicNumbers");
		public static final Class<?> CraftSound = Reflect.getClassSafe(CB_PACKAGE + ".CraftSound");
		public static final Class<?> PaperGlobalConfiguration = Reflect.getClassSafe("io.papermc.paper.configuration.GlobalConfiguration");
	}

	public static Object getMinecraftServerObject() {
		return Reflect.fastInvoke(Bukkit.getServer(), "getServer");
	}
	
	public static Object getHandle(Object obj) {
		return Reflect.getMethod(obj, "getHandle").invoke();
	}

	public static Object getHandleOfItemStack(Object obj) {
		return Reflect.getField(obj, "handle");
	}
	
	public static Object getPlayerConnection(Player player) {
		return Reflect
				.getMethod(player, "getHandle")
				.invokeResulted()
				.getField(ServerPlayerAccessor.FIELD_CONNECTION.get());
	}

	/**
	 * Unlike packets module, this method just send packet created by NMS itself (used by Spectator so packets module is not required by core)
	 */
	public static boolean sendNMSConstructedPacket(Player player, Object packet) {
		if (!PacketAccessor.TYPE.get().isInstance(packet)) {
			return false;
		}
		Object connection = getPlayerConnection(player);
		if (connection != null) {
			Reflect.fastInvoke(connection, ServerCommonPacketListenerImplAccessor.METHOD_SEND.get() != null ? ServerCommonPacketListenerImplAccessor.METHOD_SEND.get() /* 1.20.2+ */: ServerGamePacketListenerImplAccessor.METHOD_SEND.get() /* <= 1.20.1 */, packet);
			return true;
		}
		return false;
	}

	public static @NotNull Object asMinecraftComponent(@NotNull Component component) {
		return asMinecraftComponent(component.toJavaJson());
	}

	public static @NotNull Object asMinecraftComponent(@NotNull String javaJson) {
		if (Component$SerializerAccessor.METHOD_FROM_JSON.get() != null) {
			return Reflect.fastInvoke(Component$SerializerAccessor.METHOD_FROM_JSON.get(), (Object) javaJson);
		} else if (Component$SerializerAccessor.METHOD_FROM_JSON_LENIENT.get() != null) {
			return Reflect.fastInvoke(Component$SerializerAccessor.METHOD_FROM_JSON_LENIENT.get(), javaJson, RegistryAccessAccessor.CONST_EMPTY.get());
		} else if (ComponentSerializationAccessor.TYPE.get() != null) {
			return DataFixerUtils.parseComponent(javaJson);
		}
		// should not be reached!!
		throw new IllegalArgumentException("Cannot convert component to MinecraftComponent");
	}

	public static Object stackAsNMS(ItemStack item) {
		Preconditions.checkNotNull(item, "Item is null!");
		return Reflect.getMethod(CB.CraftItemStack, "asNMSCopy", ItemStack.class).invokeStatic(item);
	}

	public static ItemStack asCBStack(ItemStack item) {
		Preconditions.checkNotNull(item, "Item is null!");
		if (!Reflect.hasMethod(CB.CraftItemStack, "asCraftCopy", ItemStack.class)) {
			// Paper 26.3+: asCraftCopy no longer exists, we can reach the same result by converting ItemStack to nms copy and then converting it back. No change in Spigot.
			return nmsAsStack(stackAsNMS(item));
		}
		return (ItemStack) Reflect.getMethod(CB.CraftItemStack, "asCraftCopy", ItemStack.class).invokeStatic(item);
	}

	public static ItemStack nmsAsStack(Object nmsStack) {
		// Paper 26.3+: asCraftMirror no longer exists and asBukkitMirror got the same meaning. No change in Spigot.
		return (ItemStack) Reflect.getMethod(CB.CraftItemStack, "asCraftMirror,asBukkitMirror", ItemStackAccessor.TYPE.get()).invokeStatic(nmsStack);
	}

	public static int getEntityTypeId(String key, Class<?> clazz) {
		var registry1_19_3 = BuiltInRegistriesAccessor.CONST_ENTITY_TYPE.get();
		if (registry1_19_3 != null) {
			// 1.19.3+
			if (EntityTypeAccessor.METHOD_BY_STRING.get() == null) {
				// 26.2+
				var identifier = Reflect.fastInvoke(IdentifierAccessor.METHOD_TRY_PARSE.get(), (Object) key);
				var optional = Reflect.fastInvoke(registry1_19_3, RegistryAccessor.METHOD_GET_OPTIONAL.get(), identifier);

				return Reflect.fastInvokeResulted(registry1_19_3, RegistryAccessor.METHOD_GET_ID.get(), ((Optional<?>) optional).orElse(null)).asOptional(Integer.class).orElse(0);
			} else {
				var optional = Reflect.fastInvoke(EntityTypeAccessor.METHOD_BY_STRING.get(), (Object) key);

				return Reflect.fastInvokeResulted(registry1_19_3, RegistryAccessor.METHOD_GET_ID.get(), ((Optional<?>) optional).orElse(null)).asOptional(Integer.class).orElse(0);
			}
		} else {
			// <= 1.19.2
			var registry = RegistryAccessor.CONST_ENTITY_TYPE.get();

			if (registry != null) {
				// 1.14+
				var optional = Reflect.fastInvoke(EntityTypeAccessor.METHOD_BY_STRING.get(), (Object) key);

				if (optional instanceof Optional) {
					return Reflect.fastInvokeResulted(registry, RegistryAccessor.METHOD_GET_ID.get(), ((Optional<?>) optional).orElse(null)).asOptional(Integer.class).orElse(0);
				}

				// 1.13.X
				var nullable = Reflect.fastInvoke(EntityTypeAccessor.METHOD_FUNC_200713_A.get(), (Object) key);
				return Reflect.fastInvokeResulted(registry, RegistryAccessor.METHOD_GET_ID.get(), nullable).asOptional(Integer.class).orElse(0);
			} else {
				// 1.11 - 1.12.2
				if (EntityTypeAccessor.CONST_FIELD_191308_B.get() != null) {
					return Reflect.fastInvokeResulted(EntityTypeAccessor.CONST_FIELD_191308_B.get(), MappedRegistryAccessor.METHOD_FUNC_148757_B.get(), clazz).asOptional(Integer.class).orElse(0);
				}

				// 1.8.8 - 1.10.2
				return (int) InvocationResult.wrap(EntityTypeAccessor.CONST_FIELD_75624_E.get()).as(Map.class).get(clazz);
			}
		}
	}
}
