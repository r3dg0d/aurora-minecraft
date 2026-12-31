{
  description = "AURORA - Minecraft Fabric visual overhaul: development shell";
  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
  outputs = { self, nixpkgs }:
    let
      systems = [ "x86_64-linux" "aarch64-linux" ];
      each = f: nixpkgs.lib.genAttrs systems (s: f nixpkgs.legacyPackages.${s});
    in {
      devShells = each (pkgs:
        let libs = with pkgs; [
              libGL libglvnd vulkan-loader wayland libxkbcommon libdecor
              libx11 libxcursor libxext libxrandr libxi libxxf86vm
              openal libpulseaudio pipewire alsa-lib udev flite stdenv.cc.cc.lib
            ];
        in {
          default = pkgs.mkShell {
            packages = with pkgs; [ jdk25 gradle_9 git python3 ];
            JAVA_HOME = "${pkgs.jdk25}";
            LD_LIBRARY_PATH = "/run/opengl-driver/lib:${pkgs.lib.makeLibraryPath libs}";
          };
        });
    };
}
