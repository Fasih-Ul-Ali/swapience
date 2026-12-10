package com.swapience.boundary;

import com.swapience.entity.ProfileData;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.Validation;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Boundary. The registration screen, requirements FR1 and FR2.
 *
 * <p>Reads what was typed, hands it to {@code AuthController} and shows what comes back.
 * It does not decide whether an address or a password is acceptable.</p>
 */
public class RegistrationUI extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The one door to the platform. */
    private final transient SwapienceFacade facade;

    /** Where the name is typed. */
    private final JTextField nameField = new JTextField(22);

    /** Where the address is typed. */
    private final JTextField emailField = new JTextField(22);

    /** Where the password is typed. */
    private final JPasswordField passwordField = new JPasswordField(22);

    /** Where the department is typed. */
    private final JTextField departmentField = new JTextField(22);

    /** Where the semester is chosen. */
    private final JSpinner semesterSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 8, 1));

    /**
     * Builds the screen.
     *
     * @param facade the one door to the platform
     */
    public RegistrationUI(final SwapienceFacade facade) {
        this.facade = Validation.requireNotNull(facade, "Facade");
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        showForm();
    }

    /** Lays the form out on the screen. */
    public final void showForm() {
        removeAll();
        final JPanel head = new JPanel(new GridLayout(0, 1));
        head.add(UiSupport.heading("Open a Swapience account"));
        head.add(UiSupport.note("Only an " + Validation.UNIVERSITY_DOMAIN
                + " address can hold an account."));
        add(head, BorderLayout.NORTH);

        final JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full name"));
        form.add(nameField);
        form.add(new JLabel("University email"));
        form.add(emailField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(new JLabel("Department"));
        form.add(departmentField);
        form.add(new JLabel("Semester"));
        form.add(semesterSpinner);
        add(form, BorderLayout.CENTER);

        final JButton submit = new JButton("Create my account");
        submit.addActionListener(event -> submitRegistration());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(submit);
        add(buttons, BorderLayout.SOUTH);
        revalidate();
    }

    /** Sends what was typed to the controller, requirement FR1. */
    public void submitRegistration() {
        try {
            final ProfileData data = new ProfileData(nameField.getText(), emailField.getText(),
                    passwordField.getPassword(), (Integer) semesterSpinner.getValue(),
                    departmentField.getText());
            facade.auth().register(data);
            // Standing in for the emailed link, requirement FR2, so a demonstration can
            // carry on without a mail server.
            facade.auth().verifyStudentEmail(emailField.getText());
            UiSupport.showInfo(this, "Your account is ready. You can sign in now.");
            nameField.setText("");
            emailField.setText("");
            departmentField.setText("");
        } catch (final SwapienceException | IllegalArgumentException e) {
            UiSupport.showError(this, e.getMessage());
        } finally {
            passwordField.setText("");
        }
    }
}
