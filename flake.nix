{
  description = "Codex for Knowledge - NeoForge 1.21.1 mod + modpack + server";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = nixpkgs.legacyPackages.${system};
      jdk = pkgs.jdk21; # Minecraft 1.21.1 / NeoForge 21.1 require Java 21
    in {
      devShells.${system}.default = pkgs.mkShell {
        packages = [
          jdk
          pkgs.jdt-language-server # jdtls for Neovim
          pkgs.packwiz             # modpack manifest tool
          pkgs.git
          pkgs.jq
          pkgs.python3
        ];
        JAVA_HOME = "${jdk}";
        # Runtime libs the Minecraft client needs when launched from Gradle (runClient).
        LD_LIBRARY_PATH = pkgs.lib.makeLibraryPath (with pkgs; [
          libGL glfw openal flite libpulseaudio udev
          libx11 libxcursor libxrandr libxxf86vm libxi
          wayland libxkbcommon
        ]);
        shellHook = ''
          echo "codex-for-knowledge dev shell: $(java -version 2>&1 | head -1)"
          echo "  mod/     ./gradlew build | runClient | runServer | runData"
          echo "  pack/    packwiz refresh | packwiz serve"
          echo "  server/  docker compose up"
        '';
      };
    };
}
