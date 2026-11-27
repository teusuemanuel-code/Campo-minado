import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayDeque;
import java.util.Random;

/**
 * Campo Minado com interface gráfica (Java Swing).
 * Baseado no jogo de terminal original: mesmos níveis, mesma ideia de
 * "campo minado" (o que existe) e "campo visível" (o que o jogador vê).
 *
 * Como jogar:
 *  - Clique esquerdo: abre o quadrado
 *  - Clique direito: coloca/tira bandeira
 *  - Clique esquerdo num número já aberto: se as bandeiras em volta
 *    baterem com o número, abre os vizinhos de uma vez
 */
public class CampoMinadoGUI extends JFrame {

    // ----- Níveis (iguais ao jogo original): {linhas, colunas, minas} -----
    static final int[][] NIVEIS = { {9, 9, 10}, {16, 16, 40}, {16, 30, 99} };
    static final String[] NOMES_NIVEIS = { "Iniciante", "Intermediário", "Avançado" };

    // ----- Aparência -----
    static final int TAM = 32;      // tamanho de cada quadrado em pixels
    static final int MARGEM = 12;   // espaço em volta do tabuleiro

    static final Color FUNDO         = new Color(0x1E1F26);
    static final Color BARRA         = new Color(0x2A2C36);
    static final Color OCULTA        = new Color(0x4C6EF5);
    static final Color OCULTA_HOVER  = new Color(0x748FFC);
    static final Color REVELADA      = new Color(0xE9ECEF);
    static final Color EXPLODIU      = new Color(0xFA5252);
    static final Color TEXTO_CLARO   = new Color(0xF1F3F5);
    static final Color[] CORES_NUMEROS = {
        null,
        new Color(0x1C7ED6), // 1 azul
        new Color(0x2F9E44), // 2 verde
        new Color(0xE03131), // 3 vermelho
        new Color(0x5F3DC4), // 4 roxo
        new Color(0xC2255C), // 5 vinho
        new Color(0x0C8599), // 6 ciano
        new Color(0x343A40), // 7 preto
        new Color(0x868E96)  // 8 cinza
    };

    // ----- Estado do jogo -----
    int linhas, colunas, minas;
    boolean[][] temMina;      // o "campo minado" original
    int[][] vizinhas;         // quantas minas tem em volta de cada quadrado
    boolean[][] revelada;     // o "campo visível"
    boolean[][] bandeira;
    int quadradosDescobertos;
    int bandeirasColocadas;
    boolean primeiroClique;   // as minas só são sorteadas no 1º clique (nunca perde de cara)
    boolean jogoTerminado;
    boolean venceu;
    int explodiuL = -1, explodiuC = -1;
    int hoverL = -1, hoverC = -1;
    int segundos;

    // ----- Componentes da tela -----
    JLabel lblMinas = new JLabel();
    JLabel lblTempo = new JLabel();
    JComboBox<String> cbNivel = new JComboBox<>(NOMES_NIVEIS);
    JButton btnNovo = new JButton("Novo jogo");
    Tabuleiro tabuleiro = new Tabuleiro();
    Timer relogio;

    public CampoMinadoGUI() {
        super("Campo Minado");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(FUNDO);
        setLayout(new BorderLayout());

        add(criarBarraSuperior(), BorderLayout.NORTH);
        add(tabuleiro, BorderLayout.CENTER);

        relogio = new Timer(1000, e -> {
            if (segundos < 999) segundos++;
            atualizarPlacar();
        });

        novoJogo(0);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ===================== Barra de cima =====================

    JPanel criarBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(BARRA);
        barra.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        Font fonteMono = new Font(Font.MONOSPACED, Font.BOLD, 20);
        lblMinas.setFont(fonteMono);
        lblMinas.setForeground(new Color(0xFF8787));
        lblTempo.setFont(fonteMono);
        lblTempo.setForeground(new Color(0x8CE99A));

        btnNovo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        btnNovo.setBackground(OCULTA);
        btnNovo.setForeground(Color.WHITE);
        btnNovo.setFocusPainted(false);
        btnNovo.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        btnNovo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNovo.addActionListener(e -> novoJogo(cbNivel.getSelectedIndex()));

        cbNivel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        cbNivel.setFocusable(false);
        cbNivel.addActionListener(e -> novoJogo(cbNivel.getSelectedIndex()));

        JPanel centro = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        centro.setOpaque(false);
        centro.add(cbNivel);
        centro.add(btnNovo);

        barra.add(lblMinas, BorderLayout.WEST);
        barra.add(centro, BorderLayout.CENTER);
        barra.add(lblTempo, BorderLayout.EAST);
        return barra;
    }

    void atualizarPlacar() {
        lblMinas.setText(String.format("Minas %03d", Math.max(0, minas - bandeirasColocadas)));
        lblTempo.setText(String.format("%03d s", segundos));
    }

    // ===================== Lógica do jogo =====================

    void novoJogo(int nivel) {
        linhas = NIVEIS[nivel][0];
        colunas = NIVEIS[nivel][1];
        minas = NIVEIS[nivel][2];

        temMina = new boolean[linhas][colunas];
        vizinhas = new int[linhas][colunas];
        revelada = new boolean[linhas][colunas];
        bandeira = new boolean[linhas][colunas];
        quadradosDescobertos = 0;
        bandeirasColocadas = 0;
        primeiroClique = true;
        jogoTerminado = false;
        venceu = false;
        explodiuL = explodiuC = -1;
        segundos = 0;
        if (relogio != null) relogio.stop();

        atualizarPlacar();
        tabuleiro.setPreferredSize(new Dimension(colunas * TAM + 2 * MARGEM, linhas * TAM + 2 * MARGEM));
        pack();
        repaint();
    }

    /** Sorteia as minas evitando o quadrado clicado e os vizinhos dele. */
    void colocarMinas(int linhaSegura, int colunaSegura) {
        Random random = new Random();
        int colocadas = 0;
        while (colocadas < minas) {
            int l = random.nextInt(linhas);
            int c = random.nextInt(colunas);
            boolean pertoDoClique = Math.abs(l - linhaSegura) <= 1 && Math.abs(c - colunaSegura) <= 1;
            if (!temMina[l][c] && !pertoDoClique) {
                temMina[l][c] = true;
                colocadas++;
            }
        }
        // Conta as minas vizinhas de cada quadrado (igual ao incrementarNumerosVizinhos original)
        for (int l = 0; l < linhas; l++)
            for (int c = 0; c < colunas; c++)
                if (temMina[l][c])
                    for (int i = -1; i <= 1; i++)
                        for (int j = -1; j <= 1; j++)
                            if (dentro(l + i, c + j)) vizinhas[l + i][c + j]++;
    }

    boolean dentro(int l, int c) {
        return l >= 0 && l < linhas && c >= 0 && c < colunas;
    }

    void clicar(int l, int c, boolean botaoDireito) {
        if (jogoTerminado) return;

        if (botaoDireito) {
            if (!revelada[l][c]) {
                bandeira[l][c] = !bandeira[l][c];
                bandeirasColocadas += bandeira[l][c] ? 1 : -1;
                atualizarPlacar();
            }
        } else if (!bandeira[l][c]) {
            if (primeiroClique) {
                colocarMinas(l, c);
                primeiroClique = false;
                relogio.start();
            }
            if (revelada[l][c]) abrirVizinhos(l, c);
            else revelar(l, c);
        }
        tabuleiro.repaint();
    }

    /** Abre um quadrado. Se ele for 0, abre todos os vizinhos automaticamente. */
    void revelar(int l, int c) {
        if (jogoTerminado || revelada[l][c] || bandeira[l][c]) return;

        if (temMina[l][c]) {
            explodiuL = l;
            explodiuC = c;
            fimDeJogo(false);
            return;
        }

        ArrayDeque<int[]> fila = new ArrayDeque<>();
        fila.add(new int[]{l, c});
        while (!fila.isEmpty()) {
            int[] p = fila.poll();
            int a = p[0], b = p[1];
            if (revelada[a][b] || bandeira[a][b]) continue;
            revelada[a][b] = true;
            quadradosDescobertos++;
            if (vizinhas[a][b] == 0) {
                for (int i = -1; i <= 1; i++)
                    for (int j = -1; j <= 1; j++)
                        if (dentro(a + i, b + j) && !revelada[a + i][b + j] && !temMina[a + i][b + j])
                            fila.add(new int[]{a + i, b + j});
            }
        }

        if (quadradosDescobertos == linhas * colunas - minas) fimDeJogo(true);
    }

    /** Clique num número já aberto: se as bandeiras em volta batem, abre o resto. */
    void abrirVizinhos(int l, int c) {
        int bandeirasEmVolta = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++)
                if (dentro(l + i, c + j) && bandeira[l + i][c + j]) bandeirasEmVolta++;

        if (vizinhas[l][c] > 0 && bandeirasEmVolta == vizinhas[l][c]) {
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++)
                    if (dentro(l + i, c + j)) revelar(l + i, c + j);
        }
    }

    void fimDeJogo(boolean ganhou) {
        jogoTerminado = true;
        venceu = ganhou;
        relogio.stop();
        if (ganhou) {
            // marca todas as minas com bandeira
            for (int l = 0; l < linhas; l++)
                for (int c = 0; c < colunas; c++)
                    if (temMina[l][c] && !bandeira[l][c]) {
                        bandeira[l][c] = true;
                        bandeirasColocadas++;
                    }
            atualizarPlacar();
        }
        tabuleiro.repaint();
    }

    // ===================== Desenho do tabuleiro =====================

    class Tabuleiro extends JPanel {

        Tabuleiro() {
            setBackground(FUNDO);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseReleased(MouseEvent e) {
                    int[] pos = celulaEm(e.getX(), e.getY());
                    if (pos != null) clicar(pos[0], pos[1], SwingUtilities.isRightMouseButton(e));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoverL = hoverC = -1;
                    repaint();
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int[] pos = celulaEm(e.getX(), e.getY());
                    int nl = pos == null ? -1 : pos[0];
                    int nc = pos == null ? -1 : pos[1];
                    if (nl != hoverL || nc != hoverC) {
                        hoverL = nl;
                        hoverC = nc;
                        repaint();
                    }
                }
            });
        }

        int[] celulaEm(int x, int y) {
            if (x < MARGEM || y < MARGEM) return null;
            int c = (x - MARGEM) / TAM;
            int l = (y - MARGEM) / TAM;
            return dentro(l, c) ? new int[]{l, c} : null;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int s = TAM - 3; // tamanho do quadrado desenhado (deixa um espacinho entre eles)
            Font fonteNumero = new Font(Font.SANS_SERIF, Font.BOLD, 17);

            for (int l = 0; l < linhas; l++) {
                for (int c = 0; c < colunas; c++) {
                    int x = MARGEM + c * TAM;
                    int y = MARGEM + l * TAM;

                    boolean mostrarMina = jogoTerminado && temMina[l][c] && !bandeira[l][c];

                    if (revelada[l][c] || mostrarMina) {
                        g.setColor(l == explodiuL && c == explodiuC ? EXPLODIU : REVELADA);
                        g.fillRoundRect(x, y, s, s, 8, 8);

                        if (temMina[l][c]) {
                            desenharMina(g, x, y, s);
                        } else if (vizinhas[l][c] > 0) {
                            String n = String.valueOf(vizinhas[l][c]);
                            g.setFont(fonteNumero);
                            g.setColor(CORES_NUMEROS[vizinhas[l][c]]);
                            FontMetrics fm = g.getFontMetrics();
                            g.drawString(n, x + (s - fm.stringWidth(n)) / 2,
                                         y + (s - fm.getHeight()) / 2 + fm.getAscent());
                        }
                    } else {
                        boolean hover = !jogoTerminado && l == hoverL && c == hoverC;
                        g.setColor(hover ? OCULTA_HOVER : OCULTA);
                        g.fillRoundRect(x, y, s, s, 8, 8);
                        // brilho em cima para dar volume
                        g.setColor(new Color(255, 255, 255, 40));
                        g.fillRoundRect(x + 2, y + 2, s - 4, s / 2 - 2, 6, 6);

                        if (bandeira[l][c]) {
                            desenharBandeira(g, x, y, s);
                            // bandeira errada no fim do jogo: marca com X
                            if (jogoTerminado && !temMina[l][c]) {
                                g.setColor(EXPLODIU);
                                g.setStroke(new BasicStroke(3));
                                g.drawLine(x + 6, y + 6, x + s - 6, y + s - 6);
                                g.drawLine(x + s - 6, y + 6, x + 6, y + s - 6);
                            }
                        }
                    }
                }
            }

            if (jogoTerminado) desenharMensagemFinal(g);
            g.dispose();
        }

        void desenharMina(Graphics2D g, int x, int y, int s) {
            int cx = x + s / 2, cy = y + s / 2, r = s / 4;
            g.setColor(new Color(0x212529));
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 0; k < 4; k++) { // espinhos
                double ang = Math.PI / 4 * k;
                int dx = (int) Math.round(Math.cos(ang) * (r + 5));
                int dy = (int) Math.round(Math.sin(ang) * (r + 5));
                g.drawLine(cx - dx, cy - dy, cx + dx, cy + dy);
            }
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g.setColor(Color.WHITE); // brilho
            g.fillOval(cx - r / 2 - 1, cy - r / 2 - 1, r / 2 + 1, r / 2 + 1);
        }

        void desenharBandeira(Graphics2D g, int x, int y, int s) {
            int px = x + s / 2 - 4;
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(px, y + 7, px, y + s - 6);          // mastro
            g.drawLine(px - 4, y + s - 6, px + 6, y + s - 6); // base
            g.setColor(new Color(0xFF6B6B));
            g.fillPolygon(new int[]{px, px + 12, px}, new int[]{y + 7, y + 12, y + 17}, 3); // pano
        }

        void desenharMensagemFinal(Graphics2D g) {
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, w, h);

            String titulo = venceu ? "Você venceu!" : "Boom! Você perdeu.";
            String sub = venceu ? "Tempo: " + segundos + " segundos" : "Clique em \"Novo jogo\" para tentar de novo";

            int caixaW = Math.min(w - 40, 340), caixaH = 96;
            int cx = (w - caixaW) / 2, cy = (h - caixaH) / 2;
            g.setColor(BARRA);
            g.fillRoundRect(cx, cy, caixaW, caixaH, 18, 18);
            g.setColor(venceu ? new Color(0x8CE99A) : EXPLODIU);
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(cx, cy, caixaW, caixaH, 18, 18);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(titulo, (w - fm.stringWidth(titulo)) / 2, cy + 42);

            g.setColor(TEXTO_CLARO);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            fm = g.getFontMetrics();
            g.drawString(sub, (w - fm.stringWidth(sub)) / 2, cy + 70);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CampoMinadoGUI::new);
    }
}
