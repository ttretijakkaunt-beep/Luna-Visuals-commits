package com.angelvisuals.client.api.nullcry.cmdHelper.interfaces;

import com.angelvisuals.client.api.nullcry.cmdHelper.DispatchResult;

public interface CommandDispatcher {
    DispatchResult dispatch(String command);
}
