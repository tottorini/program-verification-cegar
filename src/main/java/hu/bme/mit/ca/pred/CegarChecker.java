package hu.bme.mit.ca.pred;

import static com.google.common.base.Preconditions.checkNotNull;

import hu.bme.mit.ca.pred.arg.ArgNode;
import hu.bme.mit.ca.pred.domain.PredPrecision;
import hu.bme.mit.ca.pred.waitlist.FifoWaitlist;
import hu.bme.mit.ca.pred.waitlist.LifoWaitlist;
import hu.bme.mit.ca.pred.waitlist.Waitlist;
import hu.bme.mit.theta.cfa.CFA;

public final class CegarChecker implements SafetyChecker {
	private final Abstractor abstractor;
	private final Refiner refiner;

	private CegarChecker(final CFA cfa, final SearchStrategy strategy) {
		checkNotNull(cfa);
		checkNotNull(strategy);
		abstractor = Abstractor.create(cfa, strategy);
		refiner = Refiner.create();
	}

	public static CegarChecker create(final CFA cfa, final SearchStrategy strategy) {
		return new CegarChecker(cfa, strategy);
	}

	@Override
	public SafetyResult check() {
		//       Implement the main CEGAR loop here, consisting of the following steps:
		//		1. Explore the abstract state space with the current precision using the Abstractor
		//		2. If an error node is found, check whether it is spurious or concretizable using the Refiner
		//		3. If the path is spurious, refine the precision by adding the new predicates from the refiner's result
		//		-> go back to 1.
		//
		//		Start with an empty set of predicates. The loop can exit when the Abstractor concludes that the model is
		//		Safe, or the Refiner concludes that it is unsafe.
		PredPrecision precision = PredPrecision.empty();
        while(true) {
            //explore abstraction
            AbstractionResult abstractionResult = abstractor.check(precision);

            if(abstractionResult.isSafe()) {
                //cannot reach error in abstraction
                return SafetyResult.safe(abstractionResult.asSafe().getRootNode());
            }

            //error node found in abstarction
            ArgNode errorNode = abstractionResult.asUnsafe().getErrorNode();

            //refinement,
            RefinementResult refinementResult = refiner.refine(errorNode);

            if(refinementResult.isUnsafe()) {
                return SafetyResult.unsafe(refinementResult.asUnsafe().getErrorNode());
            }

            //spurious -> refine precision
            PredPrecision newPrecision = refinementResult.asSpurious().getPrecision();
            precision = precision.join(newPrecision);
        }
	}

	public enum SearchStrategy {
		BREADTH_FIRST {
			@Override
			Waitlist createWaitlist() {
				return FifoWaitlist.create();
			}
		},

		DEPTH_FIRST {
			@Override
			Waitlist createWaitlist() {
				return LifoWaitlist.create();
			}
		};

		abstract Waitlist createWaitlist();
	}

}
