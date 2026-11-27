# 💣 Campo Minado em Java

Implementação do clássico **Campo Minado** em **Java**, feita durante o curso Técnico em Informática no **IFMG**.

O repositório tem duas versões do jogo:

| Arquivo | Versão | Descrição |
|---|---|---|
| `jogo.java` | Terminal | Primeira versão, jogada pelo console (entrada com `Scanner`) |
| `CampoMinadoGUI.java` | Interface gráfica | Versão em **Java Swing**, com tabuleiro clicável, cronômetro e contador de minas |

## ⚙️ Funcionalidades

- 3 níveis de dificuldade:
  - **Iniciante**: 9×9, 10 minas
  - **Intermediário**: 16×16, 40 minas
  - **Avançado**: 16×30, 99 minas
- As minas só são sorteadas depois do primeiro clique, então ninguém perde na primeira jogada
- Abertura automática das áreas vazias (busca em largura com `ArrayDeque`)
- Bandeiras com o botão direito do mouse
- "Chording": clicar num número já aberto abre os vizinhos quando as bandeiras em volta batem com o número
- Cronômetro e contador de minas restantes
- No fim do jogo, mostra as minas e marca as bandeiras colocadas no lugar errado

## 🎮 Como jogar (versão gráfica)

| Ação | Comando |
|---|---|
| Abrir um quadrado | Clique esquerdo |
| Colocar ou tirar bandeira | Clique direito |
| Abrir os vizinhos de um número | Clique esquerdo no número |
| Trocar o nível / reiniciar | Menu de nível e botão **Novo jogo** |

## ▶️ Como executar

**Pré-requisito:** JDK 8 ou superior.

```bash
git clone https://github.com/teusuemanuel-code/Campo-minado.git
cd Campo-minado

# Versão com interface gráfica
javac CampoMinadoGUI.java
java CampoMinadoGUI

# Versão de terminal
javac jogo.java
java jogo
```

## 🛠️ Tecnologias

- Java
- Java Swing (interface gráfica)
- Matrizes, recursão/BFS e lógica de jogo

## 👤 Autor

**Matheus Emanuel** · [GitHub](https://github.com/teusuemanuel-code) · [LinkedIn](https://www.linkedin.com/in/matheusemanuelufop)
