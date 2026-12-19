Put the FFmpeg build here as a file named "ffmpeg-bin" (arm64-v8a, built with
the same LocalFfmpegBuild.sh approach used by BootStudio). Any lib*.so shared
libraries that the binary needs can be placed in this folder too; they are
extracted next to the binary at runtime.
Without ffmpeg-bin the app still works, only "Create from MP4" is disabled.
