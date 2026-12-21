package com.refinedmods.refinedstorage.common.api.networking;

import org.apiguardian.api.API;

/**
 * The category that a {@link NetworkMonitorDeviceType} is shown under in the Network Monitor.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public enum NetworkMonitorDeviceCategory {
    NETWORKING,
    STORAGE,
    MONITORING,
    INPUT_AND_OUTPUT,
    WIRELESS,
    AUTOCRAFTING,
    SECURITY,
    OTHER
}
