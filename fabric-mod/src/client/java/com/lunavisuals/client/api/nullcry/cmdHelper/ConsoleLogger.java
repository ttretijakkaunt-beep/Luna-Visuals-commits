package com.lunavisuals.client.api.nullcry.cmdHelper;

import com.lunavisuals.client.api.nullcry.cmdHelper.interfaces.Logger;

public class ConsoleLogger implements Logger {

    @Override
    public void log(String message) {
        System.out.println("message = " + message);
    }
}
