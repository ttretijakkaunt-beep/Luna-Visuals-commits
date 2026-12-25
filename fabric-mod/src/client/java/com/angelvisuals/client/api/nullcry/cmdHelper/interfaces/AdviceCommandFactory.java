package com.angelvisuals.client.api.nullcry.cmdHelper.interfaces;

import com.angelvisuals.client.cmd.core.cmd_modules.CmdAssists;

public interface AdviceCommandFactory {
    CmdAssists createAssistsCommand(CommandProvider commandProvider, Logger logger);
}
