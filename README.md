# Advanced Sword Combat 0.1.0 (etapa 1: espada na parede)

**Estado: código NÃO compilado e NÃO testado no jogo.** Espere corrigir erros na primeira compilação.

## Gerar o JAR

Pelo GitHub, sem instalar nada: crie um repositório, envie o conteúdo desta pasta (inclusive `.github`),
abra a aba **Actions**, espere o `build` e baixe `advanced-sword-combat-jar`.
Se falhar, copie o log do erro e me envie.

No computador: JDK 25 e Gradle 9.6.0, depois `gradle build`. O JAR sai em `build/libs/`.

## Instalar
Minecraft 26.3, Fabric Loader 0.19.5+, Fabric API 0.161.0+26.3 e o JAR na pasta `mods`.
Em multiplayer, cliente e servidor precisam do mod.

## Controles
| Ação | Tecla (configurável em Controles) |
|---|---|
| Cravar a espada (no ar, caindo, junto à parede) | segurar V |
| Retirar | soltar V |
| Saltar para longe | Espaço |

Depois de saltar, solte e aperte V de novo.

## Configuração
`config/advsword.json`: liga/desliga, durabilidade, força do salto e atrito por material.
Espadas de outros mods: tag de item `#minecraft:swords` ou `advsword:wall_swords`.

## Roteiro de teste
- [ ] Jogo abre sem erro de mixin
- [ ] Espadas de madeira, pedra, cobre, ferro, ouro, diamante e netherita
- [ ] Paredes de pedra, madeira, terra e gelo (a descida deve mudar)
- [ ] Norte, sul, leste e oeste
- [ ] Segurar e soltar V; saltar com Espaço; tocar o chão
- [ ] 3ª pessoa: braço recua, estoca, lâmina entra no bloco; retirada tem animação própria
- [ ] 1ª pessoa: a espada aponta para a parede
- [ ] Skins Steve e Alex, com armadura
- [ ] Dois jogadores veem a animação um do outro
- [ ] Sem dano de queda enquanto cravado; durabilidade diminui

## Limitações conhecidas
- As poses foram definidas no papel: ângulos, profundidade da lâmina e posição em 1ª pessoa precisam de ajuste visual
  (edite `assets/advsword/animations/wall_sword.json`).
- Sem cinemática inversa nem cotovelos: os membros usam o esqueleto do Minecraft (cabeça, tronco, braços, pernas).
- Sons são do próprio Minecraft.
- Só paredes com face sólida inteira (cercas, vidraças finas e afins não contam).
- As demais mecânicas do documento ainda não existem.
