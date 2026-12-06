package com.focusharbor.service.media

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class WaveMediaSessionService : MediaSessionService() {
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        // TODO(Task 3.5): Return unified Wave MediaSession once Phase 0.10 sound-asset route is decided.
        return null
    }
}
