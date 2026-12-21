package com.angelvisuals.client.api.nullcry.cmdHelper;

import com.angelvisuals.client.api.nullcry.cmdHelper.interfaces.Parameters;
import com.angelvisuals.client.api.nullcry.cmdHelper.interfaces.ParametersFactory;

public class ParametersFactoryImpl implements ParametersFactory {

    @Override
    public Parameters createParameters(String message, String delimiter) {
        return new ParametersImpl(message.split(delimiter));
    }
}
