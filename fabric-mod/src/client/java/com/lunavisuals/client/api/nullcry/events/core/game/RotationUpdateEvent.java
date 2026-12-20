package com.lunavisuals.client.api.nullcry.events.core.game;

import com.lunavisuals.client.api.nullcry.events.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RotationUpdateEvent extends Event {
    byte type;
}
