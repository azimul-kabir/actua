package com.azimulkabir.actua.tile

import com.azimulkabir.actua.R
import com.azimulkabir.actua.widget.WidgetActions

/** The "Say it" Quick Settings tile (#2470): the Add transaction tile, starting from what the user says. */
class SayItTileService : AddTransactionTileService() {
    override val action = WidgetActions.SAY_IT
    override val spokenLabel = R.string.voice_say_it_description
}
