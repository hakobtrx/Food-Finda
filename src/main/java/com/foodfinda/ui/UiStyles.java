package com.foodfinda.ui;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Shared FlatLaf client-property styles for desktop controls. */
final class UiStyles {
    private UiStyles() {}
    static JButton primary(String text){return button(text,"#FDCB41","#191919");}
    static JButton secondary(String text){return button(text,"#EDEDED","#191919");}
    static JButton ghost(String text,String tooltip){JButton b=button(text,"#FFFFFF00","#6B6B6B");b.putClientProperty(FlatClientProperties.BUTTON_TYPE,FlatClientProperties.BUTTON_TYPE_BORDERLESS);b.setToolTipText(tooltip);return b;}
    static JButton pill(String text,boolean active){return button(text,active?"#FDCB41":"#EDEDED","#191919");}
    static MainWindow.RoundedPanel card(Color fill,int arc){return new MainWindow.RoundedPanel(fill,arc,new Color(228,228,228),1);}
    static JLabel statusBadge(String text,Color fill){JLabel label=new JLabel(text);label.setOpaque(true);label.setBackground(fill);label.setForeground(new Color(25,25,25));label.setFont(new Font("Poppins",Font.BOLD,12));label.setBorder(new EmptyBorder(6,9,6,9));return label;}
    static JTextField searchField(String placeholder){JTextField field=new JTextField();field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,placeholder);field.setToolTipText(placeholder);field.getAccessibleContext().setAccessibleName(placeholder);return field;}
    static JLabel sectionTitle(String text){JLabel label=new JLabel(text);label.setFont(new Font("Poppins",Font.BOLD,18));label.setForeground(new Color(25,25,25));return label;}
    static JLabel mutedText(String text){JLabel label=new JLabel(text);label.setFont(new Font("Poppins",Font.PLAIN,13));label.setForeground(new Color(107,107,107));return label;}
    static Icon searchIcon(){return new Icon(){public int getIconWidth(){return 18;}public int getIconHeight(){return 18;}public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.setColor(new Color(107,107,107));g.setStroke(new BasicStroke(1.7f));g.drawOval(x+2,y+2,10,10);g.drawLine(x+11,y+11,x+16,y+16);g.dispose();}};}
    private static JButton button(String text,String bg,String fg){JButton b=new JButton(text);b.putClientProperty(FlatClientProperties.BUTTON_TYPE,"roundRect");b.putClientProperty(FlatClientProperties.STYLE,"background: "+bg+"; foreground: "+fg);b.setFont(new Font("Poppins",Font.BOLD,13));b.setPreferredSize(new Dimension(Math.max(76,b.getFontMetrics(b.getFont()).stringWidth(text)+30),38));b.setMinimumSize(new Dimension(64,36));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.getAccessibleContext().setAccessibleName(text);b.setToolTipText(text);return b;}
}
