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

package org.screamingsandals.lib.packet;

import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;
import org.screamingsandals.lib.impl.packet.ProtocolVersions;
import org.screamingsandals.lib.world.Location;

@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true, fluent = true)
@Builder(toBuilder = true)
public class ClientboundTeleportEntityPacket extends AbstractPacket {
    private final int entityId;
    private final @NotNull Location location;
    private final boolean onGround;

    @Override
    public void write(@NotNull PacketWriter writer) {
        writer.writeVarInt(entityId);
        if (writer.protocol() >= ProtocolVersions.V26_3) {
            writer.writeBoolean(false);
        }
        if (writer.protocol() >= 100) {
            writer.writeVector(location);
        } else {
            writer.writeFixedPointVector(location);
        }
        if (writer.protocol() >= ProtocolVersions.V1_21_2) {
            // Delta movement: we do not need the entity to move
            if (writer.protocol() < ProtocolVersions.V26_3) {
                writer.writeDouble(0);
                writer.writeDouble(0);
                writer.writeDouble(0);
            }
            writer.writeFloat(location.getYaw());
            writer.writeFloat(location.getPitch());
            if (writer.protocol() >= ProtocolVersions.V26_4) {
                writer.writeFloat(0); // yHeadRot
            }
        } else {
            writer.writeByteRotation(location);
        }
        writer.writeBoolean(onGround);
    }
}
