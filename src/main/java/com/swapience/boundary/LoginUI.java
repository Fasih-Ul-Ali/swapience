package com.swapience.boundary;

import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.SampleData;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Boundary. The sign in screen, requirement FR3.
 *
 * <p>Holds no rule of its own: it passes what was typed to {@code AuthController} and
 * shows whatever comes back, including the refusal.</p>
 */
public class LoginUI extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Where the address is typed. */
    private final JTextField emailField = new JTextField(22);

    /** Where the password is typed. */
    private final JPasswordField passwordField = new JPasswordField(22);

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public LoginUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        showLogin();
    }

    /** Lays the sign in form out on the screen. */
    public final void showLogin() {
        removeAll();
        final JPanel head = new JPanel(new GridLayout(0, 1));
        head.add(UiSupport.heading("Sign in to Swapience"));
        head.add(UiSupport.note("Learn from a senior who aced it."));
        add(head, BorderLayout.NORTH);

        final JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("University email"));
        form.add(emailField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        add(form, BorderLayout.CENTER);

        final JButton submit = new JButton("Sign in");
        submit.addActionListener(event -> submitCredentials());
        passwordField.addActionListener(event -> submitCredentials());
        final JButton sample = new JButton("Fill a sample account");
        sample.addActionListener(event -> {
            emailField.setText("242102@students.au.edu.pk");
            passwordField.setText(SampleData.SAMPLE_PASSWORD);
        });
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(submit);
        buttons.add(sample);
        add(buttons, BorderLayout.SOUTH);
        revalidate();
    }

    /** Sends what was typed to the controller, requirement FR3. */
    public void submitCredentials() {
        try {
            facade.auth().authenticate(emailField.getText(),
                    new String(passwordField.getPassword()));
        } catch (final SwapienceException e) {
            UiSupport.showError(this, e.getMessage());
        } finally {
            passwordField.setText("");
        }
    }
}
