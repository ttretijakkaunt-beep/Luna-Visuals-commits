package com.lunavisuals.client.api.nullcry.cmdHelper.interfaces;

import com.lunavisuals.client.api.nullcry.cmdHelper.DispatchResult;

public interface CommandDispatcher {
    DispatchResult dispatch(String command);
}
