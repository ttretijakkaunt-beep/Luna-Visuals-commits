package com.lunavisuals.client.api.nullcry.cmdHelper.interfaces;

import com.lunavisuals.client.cmd.core.cmd_modules.CmdAssists;

public interface AdviceCommandFactory {
    CmdAssists createAssistsCommand(CommandProvider commandProvider, Logger logger);
}
