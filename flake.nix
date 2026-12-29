{
  description = "Tiki Towers, a mobile phone game from 2008, on today's computers";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.11";

  outputs = { self, nixpkgs }:
    let
      systems = [ "x86_64-linux" "aarch64-linux" ];
      forAll = f: nixpkgs.lib.genAttrs systems (system: f nixpkgs.legacyPackages.${system});
    in
    {
      packages = forAll (pkgs: rec {
        tiki-towers = pkgs.callPackage ./package.nix { };
        default = tiki-towers;
      });

      overlays.default = final: _prev: {
        tiki-towers = final.callPackage ./package.nix { };
      };

      # programs.tiki-towers.enable = true;
      nixosModules.default = import ./nix/module.nix [ "environment" "systemPackages" ];
      homeManagerModules.default = import ./nix/module.nix [ "home" "packages" ];

      checks = forAll (pkgs: {
        build = self.packages.${pkgs.stdenv.hostPlatform.system}.default;
        shellcheck = pkgs.runCommand "shellcheck" { } ''
          ${pkgs.shellcheck}/bin/shellcheck ${./tiki-towers} ${./make-zip}
          touch $out
        '';
      });
    };
}
