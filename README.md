# 🥭 MANGAiBA

**MANGAiBA** é um jogo para Android em que o objetivo é derrubar mangas de uma árvore e pegá-las com uma cesta antes que caiam no chão. Quanto mais mangas o jogador conseguir pegar, maior será sua pontuação.

---

## 🎮 Como jogar

1. **Configuração inicial:** escolha um nome/apelido, a dificuldade e o modo de jogo antes de iniciar.
2. **Mirar e arremessar:** toque e arraste na parte de cima da tela para mirar e solte para jogar a pedra.
3. **Aparar as mangas:** mova o personagem pela parte de baixo da tela para pegar as mangas com a cesta.
4. **Pontuação:**
   * Cada manga pega vale **+100 pontos**.
   * Se a manga cair no chão, você perde **25 pontos**.
5. **Limite por pedra:** cada pedra pode derrubar até **duas mangas**. Depois de acertar a primeira, ela perde velocidade.

---

## 🕹️ Modos de jogo

* **Padrão:** faça o máximo de pontos em **60 segundos**.
* **Speedrun:** você começa com **uma pedra a mais** do que a quantidade de mangas. Ao derrubar todas as mangas, uma nova rodada aparece e as pedras são renovadas. A partida termina quando as pedras acabam e ainda há mangas na árvore.
* **Tempo de arremesso:** você tem **5 segundos** para acertar uma manga. É possível jogar várias pedras nesse intervalo, e o relógio reinicia a cada acerto. Se o tempo acabar enquanto houver pedras em voo, elas continuam até acertar ou errar.

---

## ⚙️ Dificuldades

O jogo conta com quatro níveis: **Fácil**, **Médio**, **Difícil** e **Extremo**. Conforme a dificuldade aumenta:
* A **linha de mira** fica menor.
* As **mangas caem mais rápido**.
* O **personagem se movimenta mais devagar**.

---

## 🛠️ Tecnologias e recursos utilizados

* **Java:** programação das regras, movimentos, pontuação, modos de jogo e telas (`Activities`).
* **XML:** estruturação e aparência dos layouts das telas (botões, textos, listas e controles).
* **Android Studio:** ambiente de desenvolvimento, compilação e execução do projeto.
* **Canvas:** renderização e atualização contínua dos elementos da partida (árvore, mangas, pedras, mira e personagem).
* **SharedPreferences:** persistência local do apelido do jogador e do recorde no dispositivo.
* **WebService:** integração HTTP em JSON para registrar (`POST`) e consultar (`GET`) o histórico de partidas.
* **Imagens e sons:** composição visual do cenário e feedback sonoro/visual para ações como arremessar pedras, acertar mangas ou errar.

---

## 🚀 Como executar

1. Baixe e extraia o projeto.
2. Abra a pasta do projeto no **Android Studio**.
3. Aguarde a sincronização/preparação do projeto e execute em um celular Android ou emulador com **Android 7.0 (API 24) ou superior**.
4. **Histórico online:** para registrar e consultar partidas no servidor, configure um WebService e atualize a URL em `ApiService.java`. Mesmo sem conexão ou sem servidor ativo, o apelido e o recorde continuam salvos localmente no aparelho, ficando apenas o histórico online indisponível.