import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class StegoTransceiver extends JFrame {

    private JTextArea messageArea;
    private JLabel imageLabel, extractedImageLabel;
    private BufferedImage originalImage, extractedImage;
    private File currentImageFile;

    public StegoTransceiver() {
        super("Image Steganography - Transmitter & Receiver");

        // Main Layout
        setLayout(new BorderLayout());

        // Control buttons
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new FlowLayout());

        JButton loadButton = new JButton("Load Image");
        JButton embedButton = new JButton("Embed Message");
        JButton extractButton = new JButton("Extract Message");

        controlPanel.add(loadButton);
        controlPanel.add(embedButton);
        controlPanel.add(extractButton);

        // Image display panels
        JPanel imagePanel = new JPanel(new GridLayout(1, 2, 10, 10));
        imageLabel = new JLabel("Original/To Embed", JLabel.CENTER);
        extractedImageLabel = new JLabel("Encoded/Extracted Image", JLabel.CENTER);

        imageLabel.setPreferredSize(new Dimension(300, 250));
        extractedImageLabel.setPreferredSize(new Dimension(300, 250));

        imagePanel.add(imageLabel);
        imagePanel.add(extractedImageLabel);

        // Message text area
        messageArea = new JTextArea(5, 40);
        JScrollPane scrollPane = new JScrollPane(messageArea);
        messageArea.setBorder(BorderFactory.createTitledBorder("Message Area"));

        // Add components
        add(controlPanel, BorderLayout.NORTH);
        add(imagePanel, BorderLayout.CENTER);
        add(scrollPane, BorderLayout.SOUTH);

        // Button Actions
        loadButton.addActionListener(e -> loadImage());
        embedButton.addActionListener(e -> embedMessage());
        extractButton.addActionListener(e -> extractMessage());

        // Window setup
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(750, 600);
        setVisible(true);
    }

    private void loadImage() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                currentImageFile = chooser.getSelectedFile();
                originalImage = ImageIO.read(currentImageFile);
                Image scaled = originalImage.getScaledInstance(300, 250, Image.SCALE_SMOOTH);
                imageLabel.setIcon(new ImageIcon(scaled));
                imageLabel.setText("");
                extractedImageLabel.setIcon(null);
                extractedImageLabel.setText("Encoded/Extracted Image");
                messageArea.setText("");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error loading image!");
            }
        }
    }

    private void embedMessage() {
        if (originalImage == null) {
            JOptionPane.showMessageDialog(this, "Please load an image first!");
            return;
        }
        String message = messageArea.getText();
        if (message.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a message to embed!");
            return;
        }

        BufferedImage encodedImage = hideMessage(originalImage, message);

        try {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Save Embedded Image As");
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File output = chooser.getSelectedFile();
                ImageIO.write(encodedImage, "png", output);
                Image scaled = encodedImage.getScaledInstance(300, 250, Image.SCALE_SMOOTH);
                extractedImageLabel.setIcon(new ImageIcon(scaled));
                extractedImageLabel.setText("");
                JOptionPane.showMessageDialog(this, "Message embedded successfully!\nSaved at: " + output.getAbsolutePath());
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving embedded image!");
        }
    }

    private void extractMessage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Image to Extract Message");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File imageFile = chooser.getSelectedFile();
                extractedImage = ImageIO.read(imageFile);

                // Display selected image for extraction
                Image scaled = extractedImage.getScaledInstance(300, 250, Image.SCALE_SMOOTH);
                extractedImageLabel.setIcon(new ImageIcon(scaled));
                extractedImageLabel.setText("");

                // Extract message
                String extracted = revealMessage(extractedImage);
                messageArea.setText(extracted);

                JOptionPane.showMessageDialog(this, "Message extracted successfully!");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error reading image!");
            }
        }
    }

    // Hide message bits into image pixels
    private BufferedImage hideMessage(BufferedImage img, String msg) {
        BufferedImage stego = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
        int msgIndex = 0;
        String binaryMsg = toBinary(msg) + "00000000"; // EOF marker

        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int rgb = img.getRGB(x, y);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                if (msgIndex < binaryMsg.length()) {
                    blue = (blue & 0xFE) | (binaryMsg.charAt(msgIndex++) - '0');
                }

                int newRGB = (red << 16) | (green << 8) | blue;
                stego.setRGB(x, y, newRGB);
            }
        }
        return stego;
    }

    // Extract message bits from image pixels
    private String revealMessage(BufferedImage img) {
        StringBuilder binary = new StringBuilder();
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int rgb = img.getRGB(x, y);
                int blue = rgb & 0xFF;
                binary.append(blue & 1);
            }
        }

        StringBuilder msg = new StringBuilder();
        for (int i = 0; i + 8 <= binary.length(); i += 8) {
            String byteStr = binary.substring(i, i + 8);
            int charCode = Integer.parseInt(byteStr, 2);
            if (charCode == 0) break;
            msg.append((char) charCode);
        }
        return msg.toString();
    }

    private String toBinary(String msg) {
        StringBuilder binary = new StringBuilder();
        for (char c : msg.toCharArray()) {
            String bits = String.format("%8s", Integer.toBinaryString(c)).replace(' ', '0');
            binary.append(bits);
        }
        return binary.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(StegoTransceiver::new);
    }
}
