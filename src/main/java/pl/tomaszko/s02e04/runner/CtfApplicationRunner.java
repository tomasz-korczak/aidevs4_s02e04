package pl.tomaszko.s02e04.runner;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;
import pl.tomaszko.s02e04.service.CtfSolverService;
import pl.tomaszko.s02e04.service.SolverOutcome;

@Component
public class CtfApplicationRunner implements CommandLineRunner, ExitCodeGenerator {

    private final CtfSolverService ctfSolverService;
    private final SolverOutcome solverOutcome;

    private int exitCode = 1;

    public CtfApplicationRunner(CtfSolverService ctfSolverService, SolverOutcome solverOutcome) {
        this.ctfSolverService = ctfSolverService;
        this.solverOutcome = solverOutcome;
    }

    @Override
    public void run(String... args) {
        ctfSolverService.solve();

        switch (solverOutcome.getStatus()) {
            case SUCCESS -> {
                System.out.println("SUCCESS: Flag found: " + solverOutcome.getFlag().orElse(""));
                exitCode = 0;
            }
            case HARD_FAIL_VERIFICATION -> {
                System.out.println("HARD FAIL: Verification limit reached without flag");
                exitCode = 1;
            }
            case HARD_FAIL_EXPLORATION -> {
                System.out.println("HARD FAIL: Exploration limit reached without sufficient clues");
                exitCode = 1;
            }
            default -> exitCode = 1;
        }
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
