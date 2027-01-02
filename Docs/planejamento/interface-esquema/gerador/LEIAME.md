# Gerador das imagens das telas

Monta as imagens de `../design-atual/` com as texturas e as letras do próprio mod. Serve para desenhar uma tela antes de programar e para tirar medidas exatas.

- `kit.py`: peças comuns (moldura, cabeçalho, abas, botão, pergaminho, texto). `hist.py`: Missões, história. `zan.py`: Missões, Zanpakutō. `rest.py`: Personagem, Zanpakutō e Conversa. `hud.py`: as quatro imagens do HUD.
- `mc.py` lê a fonte e a barra de chefe do Minecraft direto do cliente baixado pelo ForgeGradle. Elas não são copiadas para o repositório.
- `pecas/`: imagens feitas por nós (mundos, espíritos, corpo e espada).

Precisa de Python 3 com Pillow e NumPy, e de um `./gradlew compileJava` já rodado. Para não sobrescrever as imagens aprovadas, mande a saída para outra pasta:

```bash
cd Docs/planejamento/interface-esquema/gerador && SAIDA=/tmp/telas python3 rest.py && SAIDA=/tmp/telas python3 hud.py
```

**Medidas:** a imagem usa 960x540 unidades, e o layout do jogo usa 920x528. Subtraia 20 de x e mantenha y. Texto `k=4` é escala 1 no jogo; `k=3` é 0,75.
